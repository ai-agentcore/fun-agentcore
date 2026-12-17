package cmd

import (
	"fmt"

	"funagent-cli/internal/config"
	"github.com/spf13/cobra"
)

var workspaceCmd = &cobra.Command{Use: "workspace", Short: "工作空间选择"}

func init() {
	workspaceCmd.AddCommand(
		&cobra.Command{
			Use: "list", Short: "列出当前用户获授权的工作空间",
			RunE: func(cmd *cobra.Command, args []string) error {
				cli, _, err := mustClient()
				if err != nil {
					return err
				}
				data, err := cli.Raw("GET", "/developer/workspaces", nil, nil)
				if err != nil {
					return err
				}
				return render(data, []string{"workspaceId", "workspaceName", "effective.accessMode"})
			},
		},
		&cobra.Command{
			Use: "use <workspaceId>", Short: "设置默认工作空间", Args: cobra.ExactArgs(1),
			RunE: func(cmd *cobra.Command, args []string) error {
				cfg, err := config.Load()
				if err != nil {
					return err
				}
				cfg.Workspace = args[0]
				if err := config.Save(cfg); err != nil {
					return err
				}
				fmt.Printf("默认工作空间已设为 %s\n", args[0])
				return nil
			},
		},
	)
}
