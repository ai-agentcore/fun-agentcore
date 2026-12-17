//go:build integration

package cmd

import (
	"encoding/json"
	"os"
	"path/filepath"
	"strings"
	"testing"
	"time"
)

// Opt-in API integration. The target must use a disposable, independent DB.
// Cloud operations are GET only; all writes affect local FunAgent test fixtures.
func TestLiveCLI(t *testing.T) {
	endpoint := os.Getenv("FUNAGENT_CLI_E2E_BASE_URL")
	if endpoint == "" {
		t.Skip("set FUNAGENT_CLI_E2E_BASE_URL to a disposable test backend")
	}
	adminName, password := os.Getenv("FUNAGENT_CLI_E2E_ADMIN"), os.Getenv("FUNAGENT_CLI_E2E_PASSWORD")
	if adminName == "" {
		adminName = "admin"
	}
	if password == "" {
		t.Fatal("FUNAGENT_CLI_E2E_PASSWORD is required")
	}
	dir := t.TempDir()
	calls := 0
	run := func(role string, args ...string) string {
		t.Helper()
		t.Setenv("XDG_CONFIG_HOME", filepath.Join(dir, role))
		out, err := runCLI(t, args...)
		calls++
		if err != nil {
			t.Fatalf("CLI %s failed: %v", strings.Join(args[:min(len(args), 2)], " "), err)
		}
		return out
	}
	data := func(role string, args ...string) json.RawMessage {
		t.Helper()
		out := run(role, append(args, "-o", "json")...)
		if !json.Valid([]byte(out)) {
			t.Fatalf("CLI %s did not return JSON", args[0])
		}
		return json.RawMessage(out)
	}
	object := func(raw json.RawMessage) map[string]json.RawMessage {
		t.Helper()
		var value map[string]json.RawMessage
		if err := json.Unmarshal(raw, &value); err != nil {
			t.Fatal(err)
		}
		return value
	}
	text := func(raw json.RawMessage) string {
		t.Helper()
		var value string
		if err := json.Unmarshal(raw, &value); err != nil {
			t.Fatal(err)
		}
		return value
	}
	body := func(value any) string {
		raw, err := json.Marshal(value)
		if err != nil {
			t.Fatal(err)
		}
		return string(raw)
	}
	run("admin", "login", "--endpoint", endpoint, "--role", "admin", "--account", adminName, "--password", password)
	data("admin", "whoami")
	groups := object(data("admin", "admin", "usergroup", "list"))
	if string(groups["total"]) == "0" {
		data("admin", "admin", "usergroup", "create", "--data", `{"name":"e2e-system-default"}`)
	}
	suffix := time.Now().Format("20060102150405.000000")
	group := object(data("admin", "admin", "usergroup", "create", "--data", body(map[string]string{"name": "cli-e2e-" + suffix})))
	gid, uid := text(group["id"]), ""
	defer func() {
		if uid != "" {
			run("admin", "admin", "user", "delete", uid)
		}
		if gid != "" {
			run("admin", "admin", "usergroup", "delete", gid)
		}
	}()
	data("admin", "admin", "usergroup", "list")
	data("admin", "admin", "usergroup", "get", gid)
	data("admin", "admin", "usergroup", "basic", gid, "--data", `{"description":"CLI integration"}`)
	workspace := "ws-cli-local-" + suffix
	cloud := os.Getenv("FUNAGENT_CLI_E2E_CLOUD") == "true"
	if cloud {
		page := object(data("admin", "api", "GET", "/manage/resources/workspaces", "--query", "maxResults=10"))
		var items []map[string]json.RawMessage
		_ = json.Unmarshal(page["items"], &items)
		if len(items) == 0 {
			t.Fatal("cloud list verification requires an existing Workspace")
		}
		workspace = text(items[0]["workspaceId"])
	}
	grants := body(map[string]any{"workspaces": []map[string]string{{"workspaceId": workspace, "accessMode": "ALL"}}})
	data("admin", "admin", "usergroup", "workspaces-set", gid, "--data", grants)
	data("admin", "admin", "usergroup", "workspaces", gid)
	quota := `{"items":[{"resourceType":"ManagedAgent","limit":2}]}`
	data("admin", "admin", "usergroup", "quota-set", gid, workspace, "--data", quota)
	data("admin", "admin", "usergroup", "quota", gid, workspace)
	email := "cli-" + suffix + "@example.com"
	user := object(data("admin", "admin", "user", "create", "--data", body(map[string]string{"username": "cli-" + suffix, "email": email, "initialPassword": password, "userGroupId": gid})))
	uid = text(user["id"])
	data("admin", "admin", "user", "list")
	data("admin", "admin", "user", "get", uid)
	data("admin", "admin", "user", "basic", uid, "--data", `{"username":"cli-renamed-`+suffix+`"}`)
	run("admin", "admin", "user", "disable", uid)
	run("admin", "admin", "user", "enable", uid)
	data("admin", "admin", "user", "workspaces", uid)
	data("admin", "admin", "user", "resources", uid, "--query", "workspaceId="+workspace)
	data("admin", "admin", "user", "quota-set", uid, workspace, "--data", quota)
	data("admin", "admin", "user", "quota", uid, workspace)
	run("user", "login", "--endpoint", endpoint, "--account", email, "--password", password)
	data("user", "whoami")
	data("user", "workspace", "list")
	run("user", "workspace", "use", workspace)
	if cloud {
		for _, resource := range []string{"models", "model-connections", "tools", "credentials", "memory-collections", "agent-runtimes", "knowledge-bases", "skills", "service-endpoints"} {
			data("user", "resource", resource)
		}
		for _, resource := range []string{"agent", "tool", "memory", "skill", "model-connection", "model", "credential", "endpoint", "knowledge-base"} {
			run("user", resource, "list")
		}
		data("admin", "admin", "knowledge-base", "list", workspace)
		knowledgeBases := object(data("user", "knowledge-base", "list"))
		var knowledgeItems []map[string]json.RawMessage
		if err := json.Unmarshal(knowledgeBases["items"], &knowledgeItems); err != nil {
			t.Fatal(err)
		}
		if len(knowledgeItems) > 0 {
			kb := text(knowledgeItems[0]["knowledgeBaseId"])
			for _, kind := range []string{"asset", "chunk", "source"} {
				data("user", "knowledge-base", kind, "list", kb)
			}
		} else {
			t.Log("No existing native knowledge base; asset/chunk/source CLI reads were not executed")
		}
		agents := object(data("user", "agent", "list"))
		var items []map[string]json.RawMessage
		_ = json.Unmarshal(agents["items"], &items)
		if len(items) > 0 {
			data("user", "agent", "get", text(items[0]["agentId"]), "--type", text(items[0]["type"]))
		}
	}
	// New native knowledge base commands must enforce local grants before touching cloud SDKs.
	selectedWorkspace := "ws-cli-kb-selected-" + suffix
	data("admin", "admin", "user", "workspaces-set", uid, "--data", body(map[string]any{"workspaces": []map[string]string{{"workspaceId": selectedWorkspace, "accessMode": "SELECTED"}}}))
	for _, args := range [][]string{
		{"knowledge-base", "list", "-w", "ws-cli-denied-" + suffix},
		{"knowledge-base", "asset", "list", "kb-denied", "-w", selectedWorkspace},
		{"knowledge-base", "chunk", "list", "kb-denied", "-w", selectedWorkspace},
		{"knowledge-base", "source", "list", "kb-denied", "-w", selectedWorkspace},
	} {
		t.Setenv("XDG_CONFIG_HOME", filepath.Join(dir, "user"))
		out, err := runCLI(t, args...)
		calls++
		if err == nil || !strings.Contains(out, "HTTP 403") {
			t.Fatalf("Native knowledge base command did not enforce grants: %v; %s", args, out)
		}
	}
	run("admin", "admin", "user", "delete", uid)
	uid = ""
	run("admin", "admin", "usergroup", "delete", gid)
	gid = ""
	data("admin", "api", "POST", "/admins/logout")
	t.Logf("%d actual CLI/API invocations passed; cloud resource operations were read-only", calls)
}
