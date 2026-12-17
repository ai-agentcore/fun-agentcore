package client

import (
	"encoding/json"
	"errors"
	"io"
	"net/http"
	"net/http/httptest"
	"net/url"
	"strconv"
	"strings"
	"testing"
)

func TestAPIURL(t *testing.T) {
	for _, test := range []struct {
		name, endpoint, path, want string
		query                      url.Values
	}{
		{"root", "https://example.com/", "/developer/workspaces", "https://example.com/api/developer/workspaces", nil},
		{"api-root", "https://example.com/api/", "/api/developer/workspaces", "https://example.com/api/developer/workspaces", nil},
		{"proxy-path", "https://example.com/fun/api", "/developer/account", "https://example.com/fun/api/developer/account", nil},
		{"query", "https://example.com", "/install?templateVersion=v1", "https://example.com/api/install?clientToken=id&templateVersion=v1", url.Values{"clientToken": {"id"}}},
		{"escaped-id", "https://example.com", "/items/a%2Fb%20c", "https://example.com/api/items/a%2Fb%20c", nil},
	} {
		t.Run(test.name, func(t *testing.T) {
			got, err := apiURL(test.endpoint, test.path, test.query)
			if err != nil || got != test.want {
				t.Fatalf("got %q, err=%v; want %q", got, err, test.want)
			}
		})
	}
	for _, endpoint := range []string{"", "file:///tmp", "https://u:p@example.com", "http://example.com?x=1"} {
		if _, err := apiURL(endpoint, "/path", nil); err == nil {
			t.Errorf("accepted invalid endpoint %q", endpoint)
		}
	}
	if _, err := apiURL("https://example.com", "https://elsewhere.com/path", nil); err == nil {
		t.Error("accepted absolute API path")
	}
}

func TestLoginRoles(t *testing.T) {
	for _, role := range []Role{RoleUser, RoleAdmin} {
		t.Run(string(role), func(t *testing.T) {
			spec, _ := role.spec()
			server := httptest.NewServer(http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
				if r.Method != "POST" || r.URL.Path != "/api"+spec.path {
					t.Errorf("wrong login request: %s %s", r.Method, r.URL.Path)
				}
				var body map[string]string
				if err := json.NewDecoder(r.Body).Decode(&body); err != nil {
					t.Error(err)
				}
				if body[spec.accountKey] != "account" || body["password"] != "password" {
					t.Error("wrong login fields")
				}
				http.SetCookie(w, &http.Cookie{Name: spec.cookieName, Value: "test-token"})
				_, _ = w.Write([]byte(`{"code":"200","successResponse":true,"data":{"message":"ok"}}`))
			}))
			defer server.Close()
			token, err := Login(server.URL+"/api", role, "account", "password")
			if err != nil || token != "test-token" {
				t.Fatalf("login failed: %v", err)
			}
		})
	}
}

func TestAdminLoginBodyFallback(t *testing.T) {
	server := httptest.NewServer(http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		_, _ = w.Write([]byte(`{"code":"200","successResponse":true,"data":{"access_token":"fallback-token"}}`))
	}))
	defer server.Close()
	if token, err := Login(server.URL, RoleAdmin, "admin", "password"); err != nil || token != "fallback-token" {
		t.Fatalf("body fallback failed: %v", err)
	}
}

func TestHTTPResponseContracts(t *testing.T) {
	for _, test := range []struct {
		name      string
		status    int
		body      string
		wantError bool
	}{
		{"empty-action", 200, "", false}, {"no-content", 204, "", false},
		{"success", 200, `{"successResponse":true,"code":"200","data":{"id":"one"}}`, false},
		{"business-error", 200, `{"successResponse":false,"code":"INVALID_PARAMETER","message":"bad"}`, true},
		{"unauthorized", 401, `{"successResponse":false}`, true}, {"forbidden", 403, `{"successResponse":false}`, true},
		{"server-error", 500, `{"successResponse":true,"data":{}}`, true}, {"invalid-json", 200, `not-json`, true},
	} {
		t.Run(test.name, func(t *testing.T) {
			server := httptest.NewServer(http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
				if r.Header.Get("Authorization") != "Bearer test-token" {
					t.Error("missing authentication")
				}
				w.WriteHeader(test.status)
				_, _ = w.Write([]byte(test.body))
			}))
			defer server.Close()
			_, err := New(server.URL, "test-token").Raw("GET", "/test", nil, nil)
			if (err != nil) != test.wantError {
				t.Fatalf("unexpected error: %v", err)
			}
		})
	}
}

func TestLoginDoesNotIncludeResponseBodyWhenTokenMissing(t *testing.T) {
	server := httptest.NewServer(http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		_, _ = w.Write([]byte(`{"successResponse":true,"data":{"sensitive":"do-not-print"}}`))
	}))
	defer server.Close()
	_, err := Login(server.URL, RoleUser, "account", "password")
	if err == nil || strings.Contains(err.Error(), "do-not-print") {
		t.Fatal("missing token error should not dump response data")
	}
}

func TestHTTPResponseReadFailure(t *testing.T) {
	for _, test := range []struct{ name, body string }{
		{"empty", ""},
		{"partial-json", `{"successResponse":true,"data":`},
		{"complete-json-in-truncated-response", `{"code":"200","successResponse":true,"data":{"id":"one"}}`},
	} {
		t.Run(test.name, func(t *testing.T) {
			server := httptest.NewServer(http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
				w.Header().Set("Content-Length", strconv.Itoa(len(test.body)+100))
				w.WriteHeader(http.StatusOK)
				_, _ = io.WriteString(w, test.body)
			}))
			defer server.Close()
			data, err := New(server.URL, "test-token").Raw("DELETE", "/manage/users/fixture", nil, nil)
			if !errors.Is(err, io.ErrUnexpectedEOF) {
				t.Fatalf("expected wrapped read error, got %v", err)
			}
			if len(data) != 0 {
				t.Error("an incomplete response must not return successful data")
			}
		})
	}
}
