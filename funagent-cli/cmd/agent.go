package cmd

import (
	"fmt"
	"net/url"
	"strings"

	"github.com/spf13/cobra"
)

var agentCmd = newAgentCmd()

func newAgentCmd() *cobra.Command {
	parent := &cobra.Command{Use: "agent", Short: "Agent 管理"}
	all := &cobra.Command{
		Use: "list", Short: "汇总列出 Managed、Custom 和 External Agent",
		RunE: func(cmd *cobra.Command, args []string) error {
			cli, _, err := mustClient()
			if err != nil {
				return err
			}
			base, err := workspaceBase("/agents")
			if err != nil {
				return err
			}
			query, err := parseQuery(flagQuery)
			if err != nil {
				return err
			}
			data, err := cli.Raw("GET", base, query, nil)
			if err != nil {
				return err
			}
			return render(data, []string{"agentId", "name", "type", "status", "description"})
		},
	}
	all.Flags().StringArrayVar(&flagQuery, "query", nil, "query 参数 k=v（可重复）")
	parent.AddCommand(all)
	parent.AddCommand(agentOperations()...)
	parent.AddCommand(newWorkspaceResourceCmd(resourceSpec{use: "managed", short: "托管 Harness Agent", base: "/managed-agents", idName: "agentId", cols: []string{"agentId", "name", "status", "description"}, create: true, updateMethod: "PATCH", remove: true}))
	parent.AddCommand(newWorkspaceResourceCmd(resourceSpec{use: "custom", short: "自定义镜像 Agent", base: "/custom-agents", idName: "agentId", cols: []string{"agentId", "name", "status", "description"}, create: true, updateMethod: "PATCH", remove: true}))
	external := newWorkspaceResourceCmd(resourceSpec{use: "external", short: "External Agent", base: "/external-agents", idName: "agentId", cols: []string{"agentId", "name", "status", "description"}, create: true, updateMethod: "PATCH", remove: true})
	external.AddCommand(&cobra.Command{
		Use: "bootstrap-options <agentId>", Short: "查询 External Agent 启动选项", Args: cobra.ExactArgs(1),
		RunE: func(cmd *cobra.Command, args []string) error {
			cli, _, err := mustClient()
			if err != nil {
				return err
			}
			base, err := workspaceBase("/external-agents")
			if err != nil {
				return err
			}
			data, err := cli.Raw("GET", base+"/"+url.PathEscape(args[0])+"/bootstrap/options", nil, nil)
			if err != nil {
				return err
			}
			return render(data, nil)
		},
	})
	external.AddCommand(bodyCommand("bootstrap-create <agentId>", "创建 External Agent 启动资源", "POST", func(args []string) (string, error) {
		base, err := workspaceBase("/external-agents")
		if err != nil {
			return "", err
		}
		return base + "/" + url.PathEscape(args[0]) + "/bootstrap/create", nil
	}, 1))
	parent.AddCommand(external)
	return parent
}

// Keep the original agent verbs. The new API has three distinct resource families;
// require an explicit type instead of guessing one or adding a field to its DTO.
func agentOperations() []*cobra.Command {
	var commands []*cobra.Command
	for _, action := range []string{"get", "create", "update", "delete"} {
		action := action
		var agentType string
		var command *cobra.Command
		count, use := 1, action+" <agentId>"
		if action == "create" {
			count, use = 0, action
		}
		path := func(args []string) (string, error) {
			family, err := agentFamily(agentType)
			if err != nil {
				return "", err
			}
			base, err := workspaceBase("/" + family)
			if err != nil {
				return "", err
			}
			if len(args) == 1 {
				base += "/" + url.PathEscape(args[0])
			}
			return base, nil
		}
		if action == "create" || action == "update" {
			method := "POST"
			if action == "update" {
				method = "PATCH"
			}
			command = bodyCommand(use, "创建或更新指定类型的 Agent", method, path, count)
		} else {
			method := "GET"
			if action == "delete" {
				method = "DELETE"
			}
			command = &cobra.Command{Use: use, Short: "查询或删除指定类型的 Agent", Args: cobra.ExactArgs(count), RunE: func(cmd *cobra.Command, args []string) error {
				endpoint, err := path(args)
				if err != nil {
					return err
				}
				cli, _, err := mustClient()
				if err != nil {
					return err
				}
				data, err := cli.Raw(method, endpoint, nil, nil)
				if err != nil {
					return err
				}
				if action == "delete" {
					fmt.Println("已删除:", args[0])
					return nil
				}
				return render(data, nil)
			}}
		}
		command.Flags().StringVar(&agentType, "type", "", "Agent 类型: managed、custom、external（也接受完整资源类型名）")
		_ = command.MarkFlagRequired("type")
		commands = append(commands, command)
	}
	return commands
}

func agentFamily(value string) (string, error) {
	switch strings.ToLower(strings.TrimSpace(value)) {
	case "managed", "managedagent":
		return "managed-agents", nil
	case "custom", "customagent":
		return "custom-agents", nil
	case "external", "externalagent":
		return "external-agents", nil
	default:
		return "", fmt.Errorf("--type 只能是 managed、custom 或 external")
	}
}
