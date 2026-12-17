package cmd

import (
	"encoding/json"
	"errors"
	"fmt"
	"net/url"
	"strings"

	"github.com/spf13/cobra"
)

var knowledgeBaseCmd = newKnowledgeBaseCmd()

func newKnowledgeBaseCmd() *cobra.Command {
	parent := newWorkspaceResourceCmd(resourceSpec{use: "knowledge-base", short: "原生知识库", base: "/knowledge-bases", idName: "knowledgeBaseId", cols: []string{"knowledgeBaseId", "name", "status"}, create: true, updateMethod: "PATCH"})
	parent.AddCommand(newKnowledgeBaseDeleteCmd())
	parent.AddCommand(knowledgeBaseAction("search <knowledgeBaseId>", "检索知识库", "POST", "/{0}/search", 1, true))
	asset := &cobra.Command{Use: "asset", Short: "知识库文档"}
	asset.AddCommand(
		knowledgeBaseAction("list <knowledgeBaseId>", "列出文档", "GET", "/{0}/assets", 1, false),
		knowledgeBaseAction("get <knowledgeBaseId> <assetId>", "查看文档", "GET", "/{0}/assets/{1}", 2, false),
		knowledgeBaseAction("begin-upload <knowledgeBaseId>", "申请文档上传地址", "POST", "/{0}/assets/begin-upload", 1, true),
		knowledgeBaseAction("complete-upload <knowledgeBaseId> <assetId>", "确认文档上传", "POST", "/{0}/assets/{1}/complete-upload", 2, true),
		knowledgeBaseAction("update <knowledgeBaseId> <assetId>", "更新文档", "PATCH", "/{0}/assets/{1}", 2, true),
		knowledgeBaseAction("delete <knowledgeBaseId> <assetId>", "删除文档", "DELETE", "/{0}/assets/{1}", 2, false),
		knowledgeBaseAction("download-url <knowledgeBaseId> <assetId>", "获取原文下载地址", "GET", "/{0}/assets/{1}/download-url", 2, false),
	)
	chunk := &cobra.Command{Use: "chunk", Short: "知识库分片"}
	chunk.AddCommand(
		knowledgeBaseAction("list <knowledgeBaseId>", "列出分片", "GET", "/{0}/chunks", 1, false),
		knowledgeBaseAction("get <knowledgeBaseId> <assetId> <chunkSeq>", "查看分片", "GET", "/{0}/assets/{1}/chunks/{2}", 3, false),
		knowledgeBaseAction("update <knowledgeBaseId> <assetId> <chunkSeq>", "修改分片正文或启用状态", "PATCH", "/{0}/assets/{1}/chunks/{2}", 3, true),
		knowledgeBaseAction("update-batch <knowledgeBaseId> <assetId>", "批量启停分片", "PATCH", "/{0}/assets/{1}/chunks", 2, true),
	)
	source := &cobra.Command{Use: "source", Short: "飞书或 OSS 来源"}
	source.AddCommand(
		knowledgeBaseAction("list <knowledgeBaseId>", "列出来源", "GET", "/{0}/sources", 1, false),
		knowledgeBaseAction("get <knowledgeBaseId> <sourceName>", "查看来源", "GET", "/{0}/sources/{1}", 2, false),
		knowledgeBaseAction("create <knowledgeBaseId>", "创建来源", "POST", "/{0}/sources", 1, true),
		knowledgeBaseAction("update <knowledgeBaseId> <sourceName>", "更新来源", "PUT", "/{0}/sources/{1}", 2, true),
		knowledgeBaseAction("start <knowledgeBaseId> <sourceName>", "启动来源", "POST", "/{0}/sources/{1}/start", 2, false),
		knowledgeBaseAction("pause <knowledgeBaseId> <sourceName>", "暂停来源", "POST", "/{0}/sources/{1}/pause", 2, false),
		knowledgeBaseAction("delete <knowledgeBaseId> <sourceName>", "删除来源", "DELETE", "/{0}/sources/{1}", 2, false),
	)
	parent.AddCommand(asset, chunk, source)
	return parent
}

func newKnowledgeBaseDeleteCmd() *cobra.Command {
	return &cobra.Command{Use: "delete <knowledgeBaseId>", Short: "删除原生知识库", Args: cobra.ExactArgs(1), RunE: func(cmd *cobra.Command, args []string) error {
		cli, _, err := mustClient()
		if err != nil {
			return err
		}
		base, err := workspaceBase("/knowledge-bases")
		if err != nil {
			return err
		}
		data, err := cli.Raw("DELETE", base+"/"+url.PathEscape(args[0]), nil, nil)
		if err != nil {
			return err
		}
		var result struct {
			Status    string          `json:"status"`
			LastError json.RawMessage `json:"lastError"`
		}
		if err := json.Unmarshal(data, &result); err != nil {
			return err
		}
		if jsonMode() {
			if err := render(data, nil); err != nil {
				return err
			}
		} else {
			switch result.Status {
			case "Deleted":
				fmt.Println("已删除:", args[0])
			case "Deleting":
				fmt.Println("删除处理中:", args[0])
			case "DeleteFailed":
				fmt.Println("删除失败:", args[0])
			default:
				return render(data, nil)
			}
		}
		if result.Status == "DeleteFailed" {
			return errors.New(string(result.LastError))
		}
		return nil
	}}
}

// Each action maps to one FunAgent API. Uploading bytes and polling processing are explicit caller steps.
func knowledgeBaseAction(use, short, method, route string, argCount int, body bool) *cobra.Command {
	path := func(args []string) (string, error) {
		base, err := workspaceBase("/knowledge-bases")
		if err != nil {
			return "", err
		}
		relative := route
		for i, arg := range args {
			relative = strings.ReplaceAll(relative, fmt.Sprintf("{%d}", i), url.PathEscape(arg))
		}
		return base + relative, nil
	}
	if body {
		return bodyCommand(use, short, method, path, argCount)
	}
	var queries []string
	command := &cobra.Command{Use: use, Short: short, Args: cobra.ExactArgs(argCount), RunE: func(cmd *cobra.Command, args []string) error {
		cli, _, err := mustClient()
		if err != nil {
			return err
		}
		endpoint, err := path(args)
		if err != nil {
			return err
		}
		query, err := parseQuery(queries)
		if err != nil {
			return err
		}
		data, err := cli.Raw(method, endpoint, query, nil)
		if err != nil {
			return err
		}
		return render(data, nil)
	}}
	command.Flags().StringArrayVar(&queries, "query", nil, "query 参数 k=v（可重复）")
	return command
}

func newAdminKnowledgeBaseCmd() *cobra.Command {
	parent := &cobra.Command{Use: "knowledge-base", Short: "原生知识库管理目录"}
	var queries []string
	list := &cobra.Command{Use: "list <workspaceId>", Short: "列出工作空间原生知识库", Args: cobra.ExactArgs(1), RunE: func(cmd *cobra.Command, args []string) error {
		cli, _, err := mustClient()
		if err != nil {
			return err
		}
		query, err := parseQuery(queries)
		if err != nil {
			return err
		}
		data, err := cli.Raw("GET", "/manage/resources/workspaces/"+url.PathEscape(args[0])+"/knowledge-bases", query, nil)
		if err != nil {
			return err
		}
		return render(data, []string{"knowledgeBaseId", "name", "status"})
	}}
	list.Flags().StringArrayVar(&queries, "query", nil, "query 参数 k=v（可重复）")
	parent.AddCommand(list)
	return parent
}
