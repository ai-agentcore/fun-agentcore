package cmd

import (
	"fmt"
	"net/url"
	"strings"

	"github.com/spf13/cobra"
)

var flagQuery []string // 重复的 --query k=v

var apiCmd = &cobra.Command{
	Use:   "api <METHOD> <path>",
	Short: "通用透传:直接调用 server 任意接口(自动加 /api 前缀与鉴权)",
	Long: `直接调用 funagent-server 任意接口,返回统一返回体中的 data。

示例:
  fun api GET /developer/workspaces
  fun api GET /developer/workspaces/ws-1/models
  fun api POST /developer/workspaces/ws-1/managed-agents --file agent.json
  fun api PUT /manage/users/u-1/workspaces --data '{"workspaces":[]}'`,
	Args: cobra.ExactArgs(2),
	RunE: func(cmd *cobra.Command, args []string) error {
		method := strings.ToUpper(args[0])
		path := args[1]
		if !strings.HasPrefix(path, "/") {
			path = "/" + path
		}
		c, _, err := mustClient()
		if err != nil {
			return err
		}
		body, err := readBody(flagData, flagFile)
		if err != nil {
			return err
		}
		q, err := parseQuery(flagQuery)
		if err != nil {
			return err
		}
		var in any
		if body != nil {
			in = body
		}
		data, err := c.Raw(method, path, q, in)
		if err != nil {
			return err
		}
		return render(data, nil)
	},
}

// parseQuery 把 ["k=v","a=b"] 解析成 url.Values。
func parseQuery(kvs []string) (url.Values, error) {
	if len(kvs) == 0 {
		return nil, nil
	}
	q := url.Values{}
	for _, kv := range kvs {
		k, v, ok := strings.Cut(kv, "=")
		if !ok {
			return nil, fmt.Errorf("--query 需要 k=v 形式,收到: %s", kv)
		}
		q.Add(k, v)
	}
	return q, nil
}

func init() {
	apiCmd.Flags().StringVar(&flagData, "data", "", "内联 JSON 请求体")
	apiCmd.Flags().StringVar(&flagFile, "file", "", "JSON 请求体文件")
	apiCmd.Flags().StringArrayVar(&flagQuery, "query", nil, "query 参数 k=v(可重复)")
}
