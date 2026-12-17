package cmd

import (
	"net/url"

	"github.com/spf13/cobra"
)

var mcpCmd = newMcpCmd()
var skillCmd = newSkillCmd()
var modelConnectionCmd = newWorkspaceResourceCmd(resourceSpec{use: "model-connection", short: "模型连接", base: "/model-connections", idName: "connectionId", cols: []string{"connectionId", "name", "providerType", "status"}, create: true, updateMethod: "PATCH", remove: true})
var modelCmd = newWorkspaceResourceCmd(resourceSpec{use: "model", short: "模型", base: "/models", idName: "modelId", cols: []string{"modelId", "modelName", "connectionId", "description"}, create: true, updateMethod: "PATCH", remove: true})
var credentialCmd = newWorkspaceResourceCmd(resourceSpec{use: "credential", short: "凭证", base: "/credentials", idName: "credentialId", cols: []string{"credentialId", "name", "credentialType", "description"}, create: true, updateMethod: "PUT", remove: true})
var serviceEndpointCmd = newServiceEndpointCmd()
var acrCmd = newAcrCmd()
var codePackageCmd = newCodePackageCmd()

func newMcpCmd() *cobra.Command {
	command := newWorkspaceResourceCmd(resourceSpec{use: "tool", short: "工具（MCP Server）", base: "/mcp-servers", idName: "mcpServerId", cols: []string{"mcpServerId", "name", "status", "description"}, create: true, updateMethod: "PUT", remove: true})
	command.Aliases = []string{"mcp"}
	tools := &cobra.Command{
		Use: "tools <mcpServerId>", Short: "列出 MCP Server 工具", Args: cobra.ExactArgs(1),
		RunE: func(cmd *cobra.Command, args []string) error {
			cli, _, err := mustClient()
			if err != nil {
				return err
			}
			base, err := workspaceBase("/mcp-servers")
			if err != nil {
				return err
			}
			data, err := cli.Raw("GET", base+"/"+url.PathEscape(args[0])+"/tools", nil, nil)
			if err != nil {
				return err
			}
			return render(data, nil)
		},
	}
	command.AddCommand(tools)
	return command
}

func newSkillCmd() *cobra.Command {
	command := newWorkspaceResourceCmd(resourceSpec{use: "skill", short: "Skill", base: "/skills", idName: "skillName", cols: []string{"name", "editingVersion", "enable", "description"}, create: true, remove: true})
	version := &cobra.Command{
		Use: "version <skillName> <skillVersion>", Short: "查看 Skill 指定版本", Args: cobra.ExactArgs(2),
		RunE: func(cmd *cobra.Command, args []string) error {
			cli, _, err := mustClient()
			if err != nil {
				return err
			}
			base, err := workspaceBase("/skills")
			if err != nil {
				return err
			}
			path := base + "/" + url.PathEscape(args[0]) + "/versions/" + url.PathEscape(args[1])
			data, err := cli.Raw("GET", path, nil, nil)
			if err != nil {
				return err
			}
			return render(data, nil)
		},
	}
	command.AddCommand(version)
	return command
}

func newServiceEndpointCmd() *cobra.Command {
	command := newWorkspaceResourceCmd(resourceSpec{use: "endpoint", short: "Service Endpoint", base: "/service-endpoints", idName: "serviceEndpointId", cols: []string{"serviceEndpointId", "name", "status", "endpointType"}})
	command.AddCommand(&cobra.Command{
		Use: "api-key <serviceEndpointId>", Short: "获取 Service Endpoint API Key", Args: cobra.ExactArgs(1),
		RunE: func(cmd *cobra.Command, args []string) error {
			cli, _, err := mustClient()
			if err != nil {
				return err
			}
			base, err := workspaceBase("/service-endpoints")
			if err != nil {
				return err
			}
			data, err := cli.Raw("POST", base+"/"+url.PathEscape(args[0])+"/api-key/get", nil, nil)
			if err != nil {
				return err
			}
			return render(data, nil)
		},
	})
	return command
}

func newAcrCmd() *cobra.Command {
	parent := &cobra.Command{Use: "acr", Short: "ACR 镜像查询"}
	for _, item := range []struct{ use, short, path string }{
		{"instances", "列出 ACR 实例", "/acr/instances"},
		{"repositories", "列出 ACR 仓库", "/acr/repositories"},
		{"tags", "列出镜像标签", "/acr/tags"},
	} {
		item := item
		cmd := &cobra.Command{Use: item.use, Short: item.short, RunE: func(cmd *cobra.Command, args []string) error {
			cli, _, err := mustClient()
			if err != nil {
				return err
			}
			query, err := parseQuery(flagQuery)
			if err != nil {
				return err
			}
			path, err := workspaceBase(item.path)
			if err != nil {
				return err
			}
			data, err := cli.Raw("GET", path, query, nil)
			if err != nil {
				return err
			}
			return render(data, nil)
		}}
		cmd.Flags().StringArrayVar(&flagQuery, "query", nil, "query 参数 k=v（可重复）")
		parent.AddCommand(cmd)
	}
	return parent
}

func newCodePackageCmd() *cobra.Command {
	parent := &cobra.Command{Use: "code-package", Short: "Custom Agent 代码包"}
	parent.AddCommand(bodyCommand("upload-url", "获取上传地址", "POST", func(_ []string) (string, error) { return workspaceBase("/agent-code-packages/upload-url") }, 0))
	parent.AddCommand(bodyCommand("validate", "校验 OSS 代码包", "POST", func(_ []string) (string, error) { return workspaceBase("/agent-code-packages/validate-from-oss") }, 0))
	return parent
}
