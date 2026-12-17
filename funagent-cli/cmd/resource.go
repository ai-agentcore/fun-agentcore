package cmd

import "github.com/spf13/cobra"

var resourceCmd = newResourceListCmd()

// Resource commands query the available resources in the selected workspace.
func newResourceListCmd() *cobra.Command {
	parent := &cobra.Command{Use: "resource", Short: "查询当前工作空间中可用的资源目录"}
	for _, item := range []struct{ use, short, path string }{
		{"models", "模型", "/models"},
		{"model-connections", "模型连接", "/model-connections"},
		{"tools", "工具", "/mcp-servers"},
		{"credentials", "凭据", "/credentials"},
		{"memory-collections", "记忆", "/memorystores"},
		{"agent-runtimes", "Agent", "/agents"},
		{"knowledge-bases", "知识库连接", "/knowledge-base-connections"},
		{"skills", "Skill", "/skills"},
		{"service-endpoints", "调用端点", "/service-endpoints"},
	} {
		item := item
		var queries []string
		command := &cobra.Command{Use: item.use, Short: "查询可用的" + item.short, Args: cobra.NoArgs, RunE: func(cmd *cobra.Command, args []string) error {
			cli, _, err := mustClient()
			if err != nil {
				return err
			}
			path, err := workspaceBase(item.path)
			if err != nil {
				return err
			}
			query, err := parseQuery(queries)
			if err != nil {
				return err
			}
			data, err := cli.Raw("GET", path, query, nil)
			if err != nil {
				return err
			}
			return render(data, nil)
		}}
		command.Flags().StringArrayVar(&queries, "query", nil, "query 参数 k=v（可重复）")
		parent.AddCommand(command)
	}
	return parent
}
