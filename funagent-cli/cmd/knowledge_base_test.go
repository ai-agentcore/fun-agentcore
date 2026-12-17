package cmd

import (
	"bytes"
	"encoding/json"
	"fmt"
	"io"
	"net/http"
	"net/http/httptest"
	"net/url"
	"os"
	"os/exec"
	"path/filepath"
	"reflect"
	"strings"
	"sync"
	"sync/atomic"
	"testing"

	"funagent-cli/internal/config"
)

type knowledgeBaseContract struct {
	name, method, suffix, body, response string
	args                                 []string
	query                                map[string]string
	admin                                bool
}

// Expected routes are independent of command definitions and match the 25 backend APIs.
func knowledgeBaseContracts() []knowledgeBaseContract {
	kb := `{"knowledgeBaseId":"kb-id","name":"示例知识库","description":"说明"}`
	page := `{"items":[],"nextToken":"next +/&","maxResults":10,"totalCount":0}`
	asset := `{"assetId":"asset-id","fileName":"测试.txt","status":"PROCESSING"}`
	chunk := `{"assetId":"asset-id","chunkSeq":1,"chunkToken":"version-1","enabled":false,"content":"正文"}`
	source := `{"eventStreamingName":"source-name","status":"RUNNING"}`
	return []knowledgeBaseContract{
		{name: "list", method: "GET", suffix: "", args: []string{"list"}, query: map[string]string{"maxResults": "10", "nextToken": "cursor +/&"}, response: page},
		{name: "create", method: "POST", suffix: "", args: []string{"create"}, body: `{"name":"示例知识库","embeddingModel":"text-embedding-v4","embeddingDimension":1024,"searchConfiguration":{"rerankEnabled":false}}`, query: map[string]string{"clientToken": "create-token"}, response: kb},
		{name: "get", method: "GET", suffix: "/kb-id", args: []string{"get", "kb-id"}, response: kb},
		{name: "update", method: "PATCH", suffix: "/kb-id", args: []string{"update", "kb-id"}, body: `{"description":null}`, query: map[string]string{"clientToken": "update-token"}, response: kb},
		{name: "delete", method: "DELETE", suffix: "/kb-id", args: []string{"delete", "kb-id"}, response: `{"knowledgeBaseId":"kb-id","status":"Deleted"}`},
		{name: "begin-upload", method: "POST", suffix: "/kb-id/assets/begin-upload", args: []string{"asset", "begin-upload", "kb-id"}, body: `{"fileName":"测试.txt","contentType":"text/plain","overwrite":false}`, query: map[string]string{"clientToken": "upload-token"}, response: `{"assetId":"asset-id","uploadId":"upload-id","uploadUrl":"https://example.com/upload","headers":{"Content-Type":"text/plain"}}`},
		{name: "complete-upload", method: "POST", suffix: "/kb-id/assets/asset-id/complete-upload", args: []string{"asset", "complete-upload", "kb-id", "asset-id"}, body: `{"uploadId":"upload-id"}`, response: asset},
		{name: "asset-list", method: "GET", suffix: "/kb-id/assets", args: []string{"asset", "list", "kb-id"}, query: map[string]string{"fileNamePrefix": "中文 /+", "status": "COMPLETED", "maxResults": "10", "nextToken": "asset-cursor"}, response: page},
		{name: "asset-get", method: "GET", suffix: "/kb-id/assets/asset-id", args: []string{"asset", "get", "kb-id", "asset-id"}, response: asset},
		{name: "asset-update", method: "PATCH", suffix: "/kb-id/assets/asset-id", args: []string{"asset", "update", "kb-id", "asset-id"}, body: `{"enabled":false}`, response: asset},
		{name: "asset-delete", method: "DELETE", suffix: "/kb-id/assets/asset-id", args: []string{"asset", "delete", "kb-id", "asset-id"}, response: asset},
		{name: "download-url", method: "GET", suffix: "/kb-id/assets/asset-id/download-url", args: []string{"asset", "download-url", "kb-id", "asset-id"}, response: `{"downloadUrl":"https://example.com/original","expiresAt":"2026-11-27T08:00:00Z"}`},
		{name: "chunk-list", method: "GET", suffix: "/kb-id/chunks", args: []string{"chunk", "list", "kb-id"}, query: map[string]string{"assetId": "asset-id", "enabled": "false", "keyword": "检索词", "maxResults": "10", "nextToken": "chunk-cursor"}, response: page},
		{name: "chunk-get", method: "GET", suffix: "/kb-id/assets/asset-id/chunks/1", args: []string{"chunk", "get", "kb-id", "asset-id", "1"}, response: chunk},
		{name: "chunk-update", method: "PATCH", suffix: "/kb-id/assets/asset-id/chunks/1", args: []string{"chunk", "update", "kb-id", "asset-id", "1"}, body: `{"chunkToken":"version-1","content":"新正文","enabled":false}`, query: map[string]string{"clientToken": "chunk-token +/&"}, response: `{"assetId":"asset-id","status":"PROCESSING","publishedResultAvailable":true,"chunkUpdate":{"clientToken":"chunk-token +/&","totalCount":1,"failedCount":0,"results":[{"chunkSeq":1,"status":"ACCEPTED","success":null}]}}`},
		{name: "chunk-update-batch", method: "PATCH", suffix: "/kb-id/assets/asset-id/chunks", args: []string{"chunk", "update-batch", "kb-id", "asset-id"}, body: `{"chunks":[{"chunkSeq":1,"chunkToken":"version-1","enabled":false}]}`, response: `{"assetId":"asset-id","status":"COMPLETED","publishedResultAvailable":true,"chunkUpdate":{"totalCount":1,"failedCount":1,"results":[{"chunkSeq":1,"status":"FAILED","success":false,"failureReason":"VersionConflict"}]}}`},
		{name: "search", method: "POST", suffix: "/kb-id/search", args: []string{"search", "kb-id"}, body: `{"query":"如何使用","topK":5}`, response: `{"chunks":[],"scoreType":"rrf","timeSpent":0}`},
		{name: "source-create", method: "POST", suffix: "/kb-id/sources", args: []string{"source", "create", "kb-id"}, body: `{"eventStreamingName":"source-name","roleName":"sink-role","source":{"sourceOSSParameters":{"bucketName":"bucket","prefix":"docs/"}}}`, response: `{"eventStreamingARN":"acs:eventbridge:stream/source-name"}`},
		{name: "source-list", method: "GET", suffix: "/kb-id/sources", args: []string{"source", "list", "kb-id"}, query: map[string]string{"maxResults": "10", "nextToken": "source-cursor", "namePrefix": "来源"}, response: page},
		{name: "source-get", method: "GET", suffix: "/kb-id/sources/source-name", args: []string{"source", "get", "kb-id", "source-name"}, response: source},
		{name: "source-update", method: "PUT", suffix: "/kb-id/sources/source-name", args: []string{"source", "update", "kb-id", "source-name"}, body: `{"roleName":"sink-role","source":{"sourceFeiShuDocsParameters":{"appId":"app","knowledgeSpaceName":"docs"}}}`, response: "null"},
		{name: "source-start", method: "POST", suffix: "/kb-id/sources/source-name/start", args: []string{"source", "start", "kb-id", "source-name"}, response: "null"},
		{name: "source-pause", method: "POST", suffix: "/kb-id/sources/source-name/pause", args: []string{"source", "pause", "kb-id", "source-name"}, response: "null"},
		{name: "source-delete", method: "DELETE", suffix: "/kb-id/sources/source-name", args: []string{"source", "delete", "kb-id", "source-name"}, response: "null"},
		{name: "admin-list", method: "GET", args: []string{"list", "ws-admin"}, query: map[string]string{"maxResults": "10", "nextToken": "admin-cursor"}, response: page, admin: true},
	}
}

func TestKnowledgeBaseHTTPContracts(t *testing.T) {
	for _, test := range knowledgeBaseContracts() {
		for _, workspace := range []string{"ws-test", "ws-override"} {
			t.Run(test.name+"/"+workspace, func(t *testing.T) {
				var calls atomic.Int32
				server := httptest.NewServer(http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
					calls.Add(1)
					path := "/api/developer/workspaces/" + workspace + "/knowledge-bases" + test.suffix
					if test.admin {
						path = "/api/manage/resources/workspaces/ws-admin/knowledge-bases"
					}
					if r.Method != test.method || r.URL.Path != path {
						t.Errorf("got %s %s; want %s %s", r.Method, r.URL.Path, test.method, path)
					}
					if r.Header.Get("Authorization") != "Bearer test-token" {
						t.Error("missing authentication")
					}
					expectedQuery := url.Values{}
					for key, value := range test.query {
						expectedQuery.Set(key, value)
					}
					if !reflect.DeepEqual(r.URL.Query(), expectedQuery) {
						t.Errorf("query mismatch: got %v, want %v", r.URL.Query(), expectedQuery)
					}
					if test.body != "" {
						var got, want any
						if err := json.NewDecoder(r.Body).Decode(&got); err != nil {
							t.Error(err)
						}
						_ = json.Unmarshal([]byte(test.body), &want)
						if !reflect.DeepEqual(got, want) {
							t.Errorf("request DTO changed: %v", got)
						}
					} else if raw, _ := io.ReadAll(r.Body); len(raw) != 0 {
						t.Errorf("unexpected request body: %s", raw)
					}
					_, _ = fmt.Fprintf(w, `{"successResponse":true,"code":"200","data":%s}`, test.response)
				}))
				defer server.Close()
				setupCLI(t, server.URL, "user")
				args := append([]string{"knowledge-base"}, test.args...)
				if test.admin {
					args = append([]string{"admin", "knowledge-base"}, test.args...)
				}
				if test.body != "" {
					args = append(args, "--data", test.body)
				}
				for key, value := range test.query {
					args = append(args, "--query", key+"="+value)
				}
				if workspace == "ws-override" {
					args = append(args, "-w", workspace)
				}
				out, err := runCLI(t, append(args, "-o", "json")...)
				if err != nil {
					t.Fatal(err, out)
				}
				if calls.Load() != 1 {
					t.Fatalf("expected exactly one API call, got %d", calls.Load())
				}
				var got, want any
				if err := json.Unmarshal([]byte(out), &got); err != nil {
					t.Fatal(err, out)
				}
				_ = json.Unmarshal([]byte(test.response), &want)
				if !reflect.DeepEqual(got, want) {
					t.Fatalf("response DTO changed: %s", out)
				}
			})
		}
	}
}

func TestKnowledgeBaseRequiresWorkspaceForEveryUserAction(t *testing.T) {
	for _, test := range knowledgeBaseContracts() {
		if test.admin {
			continue
		}
		t.Run(test.name, func(t *testing.T) {
			setupCLI(t, "http://127.0.0.1:1", "user")
			cfg, _ := config.Load()
			cfg.Workspace = ""
			if err := config.Save(cfg); err != nil {
				t.Fatal(err)
			}
			args := append([]string{"knowledge-base"}, test.args...)
			if test.body != "" {
				args = append(args, "--data", test.body)
			}
			out, err := runCLI(t, args...)
			if err == nil || !strings.Contains(out, "未指定工作空间") {
				t.Fatal("expected missing workspace error", out)
			}
		})
	}
}

func TestKnowledgeBaseFileBodyAndEncodedPathDoNotLeakBetweenInvocations(t *testing.T) {
	var paths []string
	var pathsMu sync.Mutex
	server := httptest.NewServer(http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		pathsMu.Lock()
		paths = append(paths, r.URL.EscapedPath())
		pathsMu.Unlock()
		var body map[string]any
		_ = json.NewDecoder(r.Body).Decode(&body)
		if description, present := body["description"]; !present || description != nil {
			t.Error("null description was not preserved")
		}
		_, _ = io.WriteString(w, `{"successResponse":true,"code":"200","data":null}`)
	}))
	defer server.Close()
	setupCLI(t, server.URL, "user")
	file := filepath.Join(t.TempDir(), "update.json")
	if err := os.WriteFile(file, []byte(`{"description":null,"roleName":"role","source":{"sourceFeiShuDocsParameters":{"appId":"app","knowledgeSpaceName":"docs"}}}`), 0600); err != nil {
		t.Fatal(err)
	}
	for _, name := range []string{"来源 +/&", "second"} {
		if out, err := runCLI(t, "knowledge-base", "source", "update", "kb-id", name, "--file", file); err != nil {
			t.Fatal(err, out)
		}
	}
	pathsMu.Lock()
	defer pathsMu.Unlock()
	if len(paths) != 2 || paths[0] != "/api/developer/workspaces/ws-test/knowledge-bases/kb-id/sources/"+url.PathEscape("来源 +/&") || !strings.HasSuffix(paths[1], "/second") {
		t.Fatal("path encoding or repeated invocation failed", paths)
	}
}

func TestKnowledgeBaseErrorPreservesBackendDetails(t *testing.T) {
	server := httptest.NewServer(http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		w.WriteHeader(http.StatusConflict)
		_, _ = io.WriteString(w, `{"successResponse":false,"code":"VersionConflict","message":"original chunk conflict; request id: kb-request"}`)
	}))
	defer server.Close()
	setupCLI(t, server.URL, "user")
	out, err := runCLI(t, "knowledge-base", "chunk", "update", "kb-id", "asset-id", "1", "--data", `{"chunkToken":"old","enabled":false}`)
	if err == nil || !strings.Contains(out, "VersionConflict") || !strings.Contains(out, "original chunk conflict") || !strings.Contains(out, "kb-request") {
		t.Fatal("backend error detail lost", out)
	}
}

// A child process exercises Execute's actual exit code and keeps stdout separate from stderr.
func TestKnowledgeBaseDeleteStates(t *testing.T) {
	if os.Getenv("FUNAGENT_CLI_DELETE_TEST_PROCESS") == "1" {
		rootCmd.SetArgs(os.Args[3:])
		Execute()
		os.Exit(0)
	}
	for _, state := range []struct{ status, message string }{
		{"Deleted", "已删除"}, {"Deleting", "删除处理中"}, {"DeleteFailed", "删除失败"},
	} {
		for _, format := range []string{"table", "json"} {
			t.Run(state.status+"/"+format, func(t *testing.T) {
				lastError := `{"code":"DeleteRejected","message":"原始平台错误；request id: kb-request"}`
				data := map[string]any{"knowledgeBaseId": "kb-id", "status": state.status,
					"description": nil, "searchConfiguration": map[string]any{"rerankEnabled": false, "vectorWeight": 0}}
				if state.status == "DeleteFailed" {
					data["lastError"] = json.RawMessage(lastError)
				}
				body, err := json.Marshal(data)
				if err != nil {
					t.Fatal(err)
				}
				var calls atomic.Int32
				server := httptest.NewServer(http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
					calls.Add(1)
					if r.Method != "DELETE" || r.URL.Path != "/api/developer/workspaces/ws-test/knowledge-bases/kb-id" {
						t.Errorf("unexpected request: %s %s", r.Method, r.URL.Path)
					}
					if r.Header.Get("Authorization") != "Bearer test-token" {
						t.Error("missing token")
					}
					_, _ = fmt.Fprintf(w, `{"code":"200","successResponse":true,"data":%s}`, body)
				}))
				defer server.Close()
				setupCLI(t, server.URL, "user")
				command := exec.Command(os.Args[0], "-test.run=^TestKnowledgeBaseDeleteStates$", "--",
					"knowledge-base", "delete", "kb-id", "-o", format)
				command.Env = append(os.Environ(), "FUNAGENT_CLI_DELETE_TEST_PROCESS=1")
				var stdout, stderr bytes.Buffer
				command.Stdout, command.Stderr = &stdout, &stderr
				err = command.Run()
				if state.status == "DeleteFailed" {
					exit, ok := err.(*exec.ExitError)
					if !ok || exit.ExitCode() != 1 {
						t.Fatalf("want exit 1, got %v; stdout=%s; stderr=%s", err, stdout.String(), stderr.String())
					}
					if stderr.String() != "错误: "+lastError+"\n" {
						t.Fatalf("original lastError lost: %s", stderr.String())
					}
				} else if err != nil || stderr.Len() != 0 {
					t.Fatalf("want exit 0 with no stderr; err=%v; stderr=%s", err, stderr.String())
				}
				if calls.Load() != 1 {
					t.Fatalf("expected one DELETE request, got %d", calls.Load())
				}
				if format == "json" {
					var got, want any
					if err := json.Unmarshal(stdout.Bytes(), &got); err != nil {
						t.Fatalf("stdout is not JSON: %s", stdout.String())
					}
					_ = json.Unmarshal(body, &want)
					if !reflect.DeepEqual(got, want) {
						t.Fatalf("delete DTO changed: %s", stdout.String())
					}
				} else if stdout.String() != state.message+": kb-id\n" {
					t.Fatalf("wrong lifecycle message: %s", stdout.String())
				}
			})
		}
	}
}
