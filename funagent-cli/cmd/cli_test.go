package cmd

import (
	"encoding/json"
	"errors"
	"fmt"
	"io"
	"net/http"
	"net/http/httptest"
	"os"
	"reflect"
	"strings"
	"sync"
	"sync/atomic"
	"testing"

	"funagent-cli/internal/config"
	"github.com/spf13/cobra"
	"github.com/spf13/pflag"
)

func setupCLI(t *testing.T, endpoint, role string) {
	t.Helper()
	t.Setenv("XDG_CONFIG_HOME", t.TempDir())
	if err := config.Save(&config.Config{Endpoint: endpoint, Role: role, Token: "test-token", Workspace: "ws-test"}); err != nil {
		t.Fatal(err)
	}
}

func runCLI(t *testing.T, args ...string) (string, error) {
	t.Helper()
	// The production entry point executes once per process. Reset every command's
	// flags here to give each in-process invocation that same initial state.
	var reset func(*cobra.Command)
	reset = func(command *cobra.Command) {
		clear := func(flag *pflag.Flag) {
			if slice, ok := flag.Value.(pflag.SliceValue); ok {
				_ = slice.Replace(nil)
			} else {
				_ = flag.Value.Set(flag.DefValue)
			}
			flag.Changed = false
		}
		command.Flags().VisitAll(clear)
		command.PersistentFlags().VisitAll(clear)
		for _, child := range command.Commands() {
			reset(child)
		}
	}
	reset(rootCmd)
	reader, writer, err := os.Pipe()
	if err != nil {
		t.Fatal(err)
	}
	previous := os.Stdout
	os.Stdout = writer
	defer func() { os.Stdout = previous; rootCmd.SetOut(nil); rootCmd.SetErr(nil); _ = reader.Close() }()
	output := make(chan string, 1)
	go func() { data, _ := io.ReadAll(reader); output <- string(data) }()
	rootCmd.SetOut(writer)
	rootCmd.SetErr(writer)
	rootCmd.SetArgs(args)
	err = rootCmd.Execute()
	if err != nil {
		_, _ = fmt.Fprintln(writer, "错误:", err)
	}
	_ = writer.Close()
	return <-output, err
}

func TestCommandHTTPContracts(t *testing.T) {
	for _, test := range []struct {
		name, method, path string
		args               []string
		body               string
	}{
		{"agent-list", "GET", "/developer/workspaces/ws-test/agents", []string{"agent", "list"}, ""},
		{"agent-get", "GET", "/developer/workspaces/ws-test/managed-agents/a1", []string{"agent", "get", "a1", "--type", "managed"}, ""},
		{"agent-create", "POST", "/developer/workspaces/ws-test/custom-agents", []string{"agent", "create", "--type", "custom", "--data", `{"name":"demo","deploymentConfig":{"containerConfiguration":{"image":"registry/image:tag"}}}`}, `{"name":"demo","deploymentConfig":{"containerConfiguration":{"image":"registry/image:tag"}}}`},
		{"agent-update", "PATCH", "/developer/workspaces/ws-test/managed-agents/a1", []string{"agent", "update", "a1", "--type", "ManagedAgent", "--data", `{"description":"changed"}`}, `{"description":"changed"}`},
		{"agent-delete", "DELETE", "/developer/workspaces/ws-test/external-agents/a1", []string{"agent", "delete", "a1", "--type", "external"}, ""},
		{"tool-list", "GET", "/developer/workspaces/ws-test/mcp-servers", []string{"tool", "list"}, ""},
		{"tool-get", "GET", "/developer/workspaces/ws-test/mcp-servers/m1", []string{"tool", "get", "m1"}, ""},
		{"tool-update", "PUT", "/developer/workspaces/ws-test/mcp-servers/m1", []string{"tool", "update", "m1", "--data", `{"name":"changed"}`}, `{"name":"changed"}`},
		{"tool-delete", "DELETE", "/developer/workspaces/ws-test/mcp-servers/m1", []string{"tool", "delete", "m1"}, ""},
		{"mcp-alias", "GET", "/developer/workspaces/ws-test/mcp-servers", []string{"mcp", "list"}, ""},
		{"memory-list", "GET", "/developer/workspaces/ws-test/memorystores", []string{"memory", "list"}, ""},
		{"memory-get", "GET", "/developer/workspaces/ws-test/memorystores/demo", []string{"memory", "get", "demo"}, ""},
		{"memory-create", "POST", "/developer/workspaces/ws-test/memorystores", []string{"memory", "create", "--data", `{"memoryStoreName":"demo"}`}, `{"memoryStoreName":"demo"}`},
		{"memory-delete", "DELETE", "/developer/workspaces/ws-test/memorystores/demo", []string{"memory", "delete", "demo"}, ""},
		{"memory-items", "GET", "/developer/workspaces/ws-test/memorystores/demo/memories", []string{"memory", "items", "demo"}, ""},
		{"admin-user-list", "GET", "/manage/users", []string{"admin", "user", "list"}, ""},
		{"admin-user-get", "GET", "/manage/users/u1", []string{"admin", "user", "get", "u1"}, ""},
		{"admin-user-create", "POST", "/manage/users", []string{"admin", "user", "create", "--data", `{"username":"demo","email":"demo@example.com","userGroupId":"g1"}`}, `{"username":"demo","email":"demo@example.com","userGroupId":"g1"}`},
		{"admin-user-delete", "DELETE", "/manage/users/u1", []string{"admin", "user", "delete", "u1"}, ""},
		{"admin-user-enable", "POST", "/manage/users/u1/enable", []string{"admin", "user", "enable", "u1"}, ""},
		{"admin-user-disable", "POST", "/manage/users/u1/disable", []string{"admin", "user", "disable", "u1"}, ""},
		{"admin-user-basic", "PATCH", "/manage/users/u1/basic", []string{"admin", "user", "basic", "u1", "--data", `{"username":"changed"}`}, `{"username":"changed"}`},
		{"admin-group-list", "GET", "/user-groups", []string{"admin", "usergroup", "list"}, ""},
		{"admin-group-get", "GET", "/user-groups/g1", []string{"admin", "usergroup", "get", "g1"}, ""},
		{"admin-group-create", "POST", "/user-groups", []string{"admin", "usergroup", "create", "--data", `{"name":"demo"}`}, `{"name":"demo"}`},
		{"admin-group-delete", "DELETE", "/user-groups/g1", []string{"admin", "usergroup", "delete", "g1"}, ""},
		{"admin-group-basic", "PUT", "/user-groups/g1/basic", []string{"admin", "usergroup", "basic", "g1", "--data", `{"name":"changed"}`}, `{"name":"changed"}`},
	} {
		t.Run(test.name, func(t *testing.T) {
			var mu sync.Mutex
			calls := 0
			server := httptest.NewServer(http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
				mu.Lock()
				calls++
				mu.Unlock()
				if r.Method != test.method || r.URL.Path != "/api"+test.path {
					t.Errorf("got %s %s; want %s /api%s", r.Method, r.URL.Path, test.method, test.path)
				}
				if r.Header.Get("Authorization") != "Bearer test-token" {
					t.Error("missing token")
				}
				if test.body != "" {
					var got, want any
					if err := json.NewDecoder(r.Body).Decode(&got); err != nil {
						t.Error(err)
					}
					_ = json.Unmarshal([]byte(test.body), &want)
					if !reflect.DeepEqual(got, want) {
						t.Error("body changed before being sent")
					}
				}
				w.Header().Set("Content-Type", "application/json")
				_, _ = io.WriteString(w, `{"code":"200","successResponse":true,"data":{"items":[]}}`)
			}))
			defer server.Close()
			setupCLI(t, server.URL, "admin")
			if out, err := runCLI(t, test.args...); err != nil {
				t.Fatalf("command failed: %v; %s", err, out)
			}
			mu.Lock()
			defer mu.Unlock()
			if calls != 1 {
				t.Fatalf("expected one HTTP request, got %d", calls)
			}
		})
	}
}

func TestResourceCatalogCommands(t *testing.T) {
	for command, path := range map[string]string{"models": "models", "model-connections": "model-connections", "tools": "mcp-servers", "credentials": "credentials", "memory-collections": "memorystores", "agent-runtimes": "agents", "knowledge-bases": "knowledge-base-connections", "skills": "skills", "service-endpoints": "service-endpoints"} {
		t.Run(command, func(t *testing.T) {
			server := httptest.NewServer(http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
				if r.Method != "GET" || r.URL.Path != "/api/developer/workspaces/override/"+path || r.URL.Query().Get("maxResults") != "10" {
					t.Errorf("wrong catalog request: %s %s", r.Method, r.URL)
				}
				_, _ = io.WriteString(w, `{"code":"200","successResponse":true,"data":{"items":[]}}`)
			}))
			defer server.Close()
			setupCLI(t, server.URL, "user")
			if out, err := runCLI(t, "resource", command, "-w", "override", "--query", "maxResults=10"); err != nil {
				t.Fatalf("%v %s", err, out)
			}
		})
	}
}

func TestNewDTOListOutput(t *testing.T) {
	for _, test := range []struct {
		name, data string
		args, want []string
	}{
		{"workspace", `[{"workspaceId":"ws-one","workspaceName":"工作空间","effective":{"accessMode":"ALL"}}]`, []string{"workspace", "list"}, []string{"ws-one", "工作空间", "ALL"}},
		{"agent", `{"items":[{"agentId":"a1","name":"demo","type":"ManagedAgent","status":"READY"}]}`, []string{"agent", "list"}, []string{"a1", "ManagedAgent", "READY"}},
		{"skill", `{"pageItems":[{"name":"my-skill","editingVersion":"v2","enable":true}]}`, []string{"skill", "list"}, []string{"my-skill", "v2", "true"}},
		{"memory", `{"items":[{"memoryStoreName":"my-memory","status":"ACTIVE"}]}`, []string{"memory", "list"}, []string{"my-memory", "ACTIVE"}},
	} {
		t.Run(test.name, func(t *testing.T) {
			server := httptest.NewServer(http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
				_, _ = fmt.Fprintf(w, `{"code":"200","successResponse":true,"data":%s}`, test.data)
			}))
			defer server.Close()
			setupCLI(t, server.URL, "user")
			out, err := runCLI(t, test.args...)
			if err != nil {
				t.Fatal(err, out)
			}
			for _, value := range test.want {
				if !strings.Contains(out, value) {
					t.Errorf("missing %q in %s", value, out)
				}
			}
			out, err = runCLI(t, append(append([]string{}, test.args...), "-o", "json")...)
			var got, want any
			_ = json.Unmarshal([]byte(test.data), &want)
			if err != nil || json.Unmarshal([]byte(out), &got) != nil || !reflect.DeepEqual(got, want) {
				t.Fatal("JSON output must preserve the full backend DTO")
			}
		})
	}
}

func TestLoginWorkspaceAndWhoami(t *testing.T) {
	for _, role := range []string{"user", "admin"} {
		t.Run(role, func(t *testing.T) {
			path, cookie, accountKey := "/developer/login", "auth_token_developer", "email"
			accountData := `{"id":"u1","userName":"用户","email":"user@example.com","status":1}`
			if role == "admin" {
				path, cookie, accountKey = "/admins/login", "auth_token_admin", "username"
				accountData = `{"adminId":"admin1","username":"管理员"}`
			}
			server := httptest.NewServer(http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
				if r.Method == "POST" {
					if r.URL.Path != "/api"+path {
						t.Error("wrong login path")
					}
					var body map[string]string
					_ = json.NewDecoder(r.Body).Decode(&body)
					if body[accountKey] != "test-account" {
						t.Error("wrong login identity field")
					}
					http.SetCookie(w, &http.Cookie{Name: cookie, Value: "cli-token"})
					_, _ = io.WriteString(w, `{"code":"200","successResponse":true,"data":{"message":"ok"}}`)
					return
				}
				want := "/api/developer/account"
				if role == "admin" {
					want = "/api/admins"
				}
				if r.URL.Path != want || r.Header.Get("Authorization") != "Bearer cli-token" {
					t.Error("wrong whoami request or saved token")
				}
				_, _ = fmt.Fprintf(w, `{"code":"200","successResponse":true,"data":%s}`, accountData)
			}))
			defer server.Close()
			t.Setenv("XDG_CONFIG_HOME", t.TempDir())
			if out, err := runCLI(t, "login", "--endpoint", server.URL+"/api", "--role", role, "--account", "test-account", "--password", "test-password"); err != nil {
				t.Fatal(err, out)
			}
			cfg, err := config.Load()
			if err != nil || cfg.Role != role || cfg.Token != "cli-token" {
				t.Fatal("login did not save the expected role/token")
			}
			if out, err := runCLI(t, "workspace", "use", "ws-selected"); err != nil {
				t.Fatal(err, out)
			}
			cfg, _ = config.Load()
			if cfg.Workspace != "ws-selected" {
				t.Error("default workspace was not persisted")
			}
			out, err := runCLI(t, "whoami", "-o", "json")
			var got map[string]any
			if err != nil || json.Unmarshal([]byte(out), &got) != nil {
				t.Fatal("whoami must support JSON output", out)
			}
			out, err = runCLI(t, "whoami")
			if err != nil || !strings.Contains(out, "ID:") {
				t.Fatal(err, out)
			}
		})
	}
}

func TestAPICommandAndEmptyResponse(t *testing.T) {
	server := httptest.NewServer(http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		if r.URL.Path != "/api/admins/logout" || r.Method != "POST" || r.URL.Query().Get("example") != "value" {
			t.Errorf("wrong generic API request: %s %s", r.Method, r.URL)
		}
		w.WriteHeader(200)
	}))
	defer server.Close()
	setupCLI(t, server.URL+"/api", "admin")
	if out, err := runCLI(t, "api", "POST", "/api/admins/logout", "--query", "example=value"); err != nil || strings.TrimSpace(out) != "null" {
		t.Fatal(err, out)
	}
}

func TestRejectsInvalidInputBeforeHTTP(t *testing.T) {
	for _, test := range []struct {
		name string
		args []string
		want string
	}{
		{"agent-type-required", []string{"agent", "create", "--data", `{}`}, "type"},
		{"agent-type-invalid", []string{"agent", "delete", "id", "--type", "other"}, "--type"},
		{"invalid-json", []string{"tool", "update", "id", "--data", "invalid"}, "JSON"},
		{"workspace-required", []string{"tool", "list"}, "未指定工作空间"},
		{"bad-query", []string{"agent", "list", "--query", "bad"}, "k=v"},
	} {
		t.Run(test.name, func(t *testing.T) {
			setupCLI(t, "http://127.0.0.1:1", "user")
			if test.name == "workspace-required" {
				cfg, _ := config.Load()
				cfg.Workspace = ""
				_ = config.Save(cfg)
			}
			out, err := runCLI(t, test.args...)
			if err == nil || !strings.Contains(out, test.want) {
				t.Fatal("expected local validation error", out)
			}
		})
	}
}

func TestRetiredCommandsAreNotRegistered(t *testing.T) {
	for _, args := range [][]string{{"knowledge", "list"}, {"knowledge-connection", "list"}, {"knowledgeconnection", "list"}, {"space", "list"}, {"admin", "userspace", "list"}, {"admin", "work-order", "list"}, {"resource", "model-proxies"}, {"resource", "functions"}, {"prompt", "list"}, {"agent", "copy", "id"}} {
		found, _, err := rootCmd.Find(args)
		if err == nil && found.RunE != nil {
			t.Errorf("retired/unimplemented command is registered: %v", args)
		}
	}
}

func auxiliaryCommands() []struct {
	name, method, suffix, body string
	args                       []string
	query                      map[string]string
} {
	return []struct {
		name, method, suffix, body string
		args                       []string
		query                      map[string]string
	}{
		{"acr-instances", "GET", "/acr/instances", "", []string{"acr", "instances"}, nil},
		{"acr-repositories", "GET", "/acr/repositories", "", []string{"acr", "repositories", "--query", "instanceType=enterprise", "--query", "instanceId=cri-test"}, map[string]string{"instanceType": "enterprise", "instanceId": "cri-test"}},
		{"acr-tags", "GET", "/acr/tags", "", []string{"acr", "tags", "--query", "instanceType=enterprise", "--query", "instanceId=cri-test", "--query", "repoId=crr-test"}, map[string]string{"instanceType": "enterprise", "instanceId": "cri-test", "repoId": "crr-test"}},
		{"code-package-upload-url", "POST", "/agent-code-packages/upload-url", `{"fileName":"agent.zip","fileSize":1024,"format":"zip"}`, []string{"code-package", "upload-url", "--data", `{"fileName":"agent.zip","fileSize":1024,"format":"zip"}`}, nil},
		{"code-package-validate", "POST", "/agent-code-packages/validate-from-oss", `{"ossBucketName":"test-bucket","ossObjectName":"agent.zip"}`, []string{"code-package", "validate", "--data", `{"ossBucketName":"test-bucket","ossObjectName":"agent.zip"}`}, nil},
	}
}

func TestAuxiliaryCommandWorkspaceContracts(t *testing.T) {
	for _, test := range auxiliaryCommands() {
		for _, workspace := range []string{"ws-test", "ws-override"} {
			t.Run(test.name+"/"+workspace, func(t *testing.T) {
				var calls atomic.Int32
				server := httptest.NewServer(http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
					calls.Add(1)
					want := "/api/developer/workspaces/" + workspace + test.suffix
					if r.Method != test.method || r.URL.Path != want {
						t.Errorf("got %s %s; want %s %s", r.Method, r.URL.Path, test.method, want)
						http.NotFound(w, r)
						return
					}
					if r.Header.Get("Authorization") != "Bearer test-token" {
						t.Error("missing authentication")
					}
					for key, value := range test.query {
						if r.URL.Query().Get(key) != value {
							t.Errorf("missing query parameter %s", key)
						}
					}
					if test.body != "" {
						var got, expected any
						if err := json.NewDecoder(r.Body).Decode(&got); err != nil {
							t.Error(err)
						}
						_ = json.Unmarshal([]byte(test.body), &expected)
						if !reflect.DeepEqual(got, expected) {
							t.Error("code-package request body changed")
						}
						if r.Header.Get("Content-Type") != "application/json" {
							t.Error("missing JSON content type")
						}
					}
					_, _ = io.WriteString(w, `{"code":"200","successResponse":true,"data":{}}`)
				}))
				defer server.Close()
				setupCLI(t, server.URL, "user")
				args := append([]string{}, test.args...)
				if workspace == "ws-override" {
					args = append(args, "-w", workspace)
				}
				if out, err := runCLI(t, args...); err != nil {
					t.Fatal(err, out)
				}
				if calls.Load() != 1 {
					t.Errorf("expected one request, got %d", calls.Load())
				}
			})
		}
	}
}

func TestAuxiliaryCommandsRequireWorkspace(t *testing.T) {
	for _, test := range auxiliaryCommands() {
		t.Run(test.name, func(t *testing.T) {
			var calls atomic.Int32
			server := httptest.NewServer(http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
				calls.Add(1)
				_, _ = io.WriteString(w, `{"code":"200","successResponse":true,"data":{}}`)
			}))
			defer server.Close()
			setupCLI(t, server.URL, "user")
			cfg, err := config.Load()
			if err != nil {
				t.Fatal(err)
			}
			cfg.Workspace = ""
			if err := config.Save(cfg); err != nil {
				t.Fatal(err)
			}
			out, err := runCLI(t, test.args...)
			if err == nil || !strings.Contains(out, "未指定工作空间") {
				t.Errorf("expected missing workspace error, got %v %s", err, out)
			}
			if calls.Load() != 0 {
				t.Error("must reject locally before sending HTTP")
			}
		})
	}
}

func TestDeleteResponseReadFailure(t *testing.T) {
	server := httptest.NewServer(http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		if r.Method != "DELETE" || r.URL.Path != "/api/developer/workspaces/ws-test/mcp-servers/mcp-one" {
			t.Error("unexpected delete request")
		}
		w.Header().Set("Content-Length", "100")
		w.WriteHeader(http.StatusOK)
		// Returning without the promised body simulates a connection cut after headers.
	}))
	defer server.Close()
	setupCLI(t, server.URL, "user")
	out, err := runCLI(t, "tool", "delete", "mcp-one")
	if !errors.Is(err, io.ErrUnexpectedEOF) {
		t.Errorf("expected response read error, got %v", err)
	}
	if strings.Contains(out, "已删除") {
		t.Error("an incomplete response must not report successful deletion")
	}
}
