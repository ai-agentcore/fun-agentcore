package cmd

import (
	"net/url"

	"github.com/spf13/cobra"
)

var memoryCmd = newMemoryCmd()

func memoryItemPath(args []string, suffix string) (string, error) {
	base, err := workspaceBase("/memorystores")
	if err != nil {
		return "", err
	}
	path := base + "/" + url.PathEscape(args[0]) + "/memories"
	if suffix != "" {
		path += "/" + url.PathEscape(suffix)
	}
	return path, nil
}

func newMemoryCmd() *cobra.Command {
	parent := newWorkspaceResourceCmd(resourceSpec{use: "memory", short: "记忆", base: "/memorystores", idName: "memoryStoreName", cols: []string{"memoryStoreName", "status", "description"}, create: true, updateMethod: "PUT", remove: true})
	items := &cobra.Command{
		Use: "items <memoryStoreName>", Short: "列出记忆项", Args: cobra.ExactArgs(1),
		RunE: func(cmd *cobra.Command, args []string) error {
			cli, _, err := mustClient()
			if err != nil {
				return err
			}
			path, err := memoryItemPath(args, "")
			if err != nil {
				return err
			}
			query, err := parseQuery(flagQuery)
			if err != nil {
				return err
			}
			data, err := cli.Raw("GET", path, query, nil)
			if err != nil {
				return err
			}
			return render(data, nil)
		},
	}
	items.Flags().StringArrayVar(&flagQuery, "query", nil, "query 参数 k=v（可重复）")
	parent.AddCommand(items)
	parent.AddCommand(bodyCommand("item-create <memoryStoreName>", "创建记忆项", "POST", func(args []string) (string, error) { return memoryItemPath(args, "") }, 1))
	parent.AddCommand(bodyCommand("search <memoryStoreName>", "搜索记忆项", "POST", func(args []string) (string, error) {
		path, err := memoryItemPath(args, "")
		return path + "/search", err
	}, 1))
	parent.AddCommand(bodyCommand("item-update <memoryStoreName> <memoryId>", "更新记忆项", "PUT", func(args []string) (string, error) { return memoryItemPath(args, args[1]) }, 2))
	parent.AddCommand(&cobra.Command{
		Use: "item-get <memoryStoreName> <memoryId>", Short: "查看记忆项", Args: cobra.ExactArgs(2),
		RunE: func(cmd *cobra.Command, args []string) error {
			cli, _, err := mustClient()
			if err != nil {
				return err
			}
			path, err := memoryItemPath(args, args[1])
			if err != nil {
				return err
			}
			data, err := cli.Raw("GET", path, nil, nil)
			if err != nil {
				return err
			}
			return render(data, nil)
		},
	})
	parent.AddCommand(&cobra.Command{
		Use: "item-delete <memoryStoreName> <memoryId>", Short: "删除记忆项", Args: cobra.ExactArgs(2),
		RunE: func(cmd *cobra.Command, args []string) error {
			cli, _, err := mustClient()
			if err != nil {
				return err
			}
			path, err := memoryItemPath(args, args[1])
			if err != nil {
				return err
			}
			_, err = cli.Raw("DELETE", path, nil, nil)
			return err
		},
	})
	parent.AddCommand(&cobra.Command{
		Use: "task <memoryStoreName> <taskId>", Short: "查询记忆异步任务", Args: cobra.ExactArgs(2),
		RunE: func(cmd *cobra.Command, args []string) error {
			cli, _, err := mustClient()
			if err != nil {
				return err
			}
			base, err := workspaceBase("/memorystores")
			if err != nil {
				return err
			}
			path := base + "/" + url.PathEscape(args[0]) + "/memory-tasks/" + url.PathEscape(args[1])
			data, err := cli.Raw("GET", path, nil, nil)
			if err != nil {
				return err
			}
			return render(data, nil)
		},
	})
	return parent
}
