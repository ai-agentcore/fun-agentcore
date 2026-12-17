package cmd

import (
	"fmt"
	"net/url"

	"github.com/spf13/cobra"
)

type resourceSpec struct {
	use          string
	short        string
	base         string
	idName       string
	cols         []string
	create       bool
	updateMethod string
	remove       bool
}

func workspaceBase(base string) (string, error) {
	_, cfg, err := mustClient()
	if err != nil {
		return "", err
	}
	workspace, err := resolveWorkspace(cfg)
	if err != nil {
		return "", err
	}
	return "/developer/workspaces/" + url.PathEscape(workspace) + base, nil
}

func newWorkspaceResourceCmd(spec resourceSpec) *cobra.Command {
	parent := &cobra.Command{Use: spec.use, Short: spec.short}
	list := &cobra.Command{
		Use: "list", Short: "列出" + spec.short,
		RunE: func(cmd *cobra.Command, args []string) error {
			cli, _, err := mustClient()
			if err != nil {
				return err
			}
			base, err := workspaceBase(spec.base)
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
			return render(data, spec.cols)
		},
	}
	list.Flags().StringArrayVar(&flagQuery, "query", nil, "query 参数 k=v（可重复）")
	get := &cobra.Command{
		Use: "get <" + spec.idName + ">", Short: "查看" + spec.short + "详情", Args: cobra.ExactArgs(1),
		RunE: func(cmd *cobra.Command, args []string) error {
			cli, _, err := mustClient()
			if err != nil {
				return err
			}
			base, err := workspaceBase(spec.base)
			if err != nil {
				return err
			}
			data, err := cli.Raw("GET", base+"/"+url.PathEscape(args[0]), nil, nil)
			if err != nil {
				return err
			}
			return render(data, nil)
		},
	}
	parent.AddCommand(list, get)
	if spec.create {
		parent.AddCommand(bodyCommand("create", "创建"+spec.short, "POST", func(_ []string) (string, error) { return workspaceBase(spec.base) }, 0))
	}
	if spec.updateMethod != "" {
		parent.AddCommand(bodyCommand("update <"+spec.idName+">", "更新"+spec.short, spec.updateMethod, func(args []string) (string, error) {
			base, err := workspaceBase(spec.base)
			if err != nil {
				return "", err
			}
			return base + "/" + url.PathEscape(args[0]), nil
		}, 1))
	}
	if spec.remove {
		parent.AddCommand(&cobra.Command{
			Use: "delete <" + spec.idName + ">", Short: "删除" + spec.short, Args: cobra.ExactArgs(1),
			RunE: func(cmd *cobra.Command, args []string) error {
				cli, _, err := mustClient()
				if err != nil {
					return err
				}
				base, err := workspaceBase(spec.base)
				if err != nil {
					return err
				}
				if _, err = cli.Raw("DELETE", base+"/"+url.PathEscape(args[0]), nil, nil); err != nil {
					return err
				}
				fmt.Println("已删除:", args[0])
				return nil
			},
		})
	}
	return parent
}

func bodyCommand(use, short, method string, path func([]string) (string, error), argCount int) *cobra.Command {
	var queries []string
	command := &cobra.Command{
		Use: use, Short: short, Args: cobra.ExactArgs(argCount),
		RunE: func(cmd *cobra.Command, args []string) error {
			cli, _, err := mustClient()
			if err != nil {
				return err
			}
			body, err := readBody(flagData, flagFile)
			if err != nil {
				return err
			}
			if body == nil {
				return fmt.Errorf("需要 --data 或 --file 提供 JSON 请求体")
			}
			endpoint, err := path(args)
			if err != nil {
				return err
			}
			query, err := parseQuery(queries)
			if err != nil {
				return err
			}
			data, err := cli.Raw(method, endpoint, query, body)
			if err != nil {
				return err
			}
			return render(data, nil)
		},
	}
	command.Flags().StringVar(&flagData, "data", "", "内联 JSON 请求体")
	command.Flags().StringVar(&flagFile, "file", "", "JSON 请求体文件")
	command.Flags().StringArrayVar(&queries, "query", nil, "query 参数 k=v（可重复，如 clientToken=...）")
	return command
}
