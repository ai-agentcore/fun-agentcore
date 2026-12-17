package cmd

import (
	"encoding/json"
	"fmt"
	"os"

	"funagent-cli/internal/client"
	"funagent-cli/internal/config"
	"funagent-cli/internal/output"

	"github.com/spf13/cobra"
)

var (
	flagOutput    string
	flagWorkspace string
	flagData      string
	flagFile      string
)

var version = "dev"

var rootCmd = &cobra.Command{
	Use:               "fun",
	Short:             "FunAgent CLI",
	Version:           version,
	SilenceUsage:      true,
	SilenceErrors:     true,
	CompletionOptions: cobra.CompletionOptions{DisableDefaultCmd: true},
}

func Execute() {
	if err := rootCmd.Execute(); err != nil {
		fmt.Fprintln(os.Stderr, "错误:", err)
		os.Exit(1)
	}
}

func init() {
	rootCmd.PersistentFlags().StringVarP(&flagOutput, "output", "o", "table", "输出格式: table 或 json")
	rootCmd.PersistentFlags().StringVarP(&flagWorkspace, "workspace", "w", "", "工作空间 ID（覆盖默认工作空间）")
	rootCmd.AddCommand(
		loginCmd,
		whoamiCmd,
		workspaceCmd,
		agentCmd,
		memoryCmd,
		knowledgeBaseCmd,
		mcpCmd,
		resourceCmd,
		skillCmd,
		modelConnectionCmd,
		modelCmd,
		credentialCmd,
		serviceEndpointCmd,
		acrCmd,
		codePackageCmd,
		apiCmd,
		adminCmd,
	)
}

func mustClient() (*client.Client, *config.Config, error) {
	cfg, err := config.Require()
	if err != nil {
		return nil, nil, err
	}
	return client.New(cfg.Endpoint, cfg.Token), cfg, nil
}

func resolveWorkspace(cfg *config.Config) (string, error) {
	if flagWorkspace != "" {
		return flagWorkspace, nil
	}
	if cfg.Workspace != "" {
		return cfg.Workspace, nil
	}
	return "", fmt.Errorf("未指定工作空间，请用 -w <workspaceId> 或先执行 fun workspace use <workspaceId>")
}

func jsonMode() bool { return output.Format(flagOutput) == output.FormatJSON }

func render(data []byte, cols []string) error {
	if jsonMode() || len(cols) == 0 {
		return output.Raw(data)
	}
	return output.Table(unwrapItems(data), cols)
}

func unwrapItems(data []byte) []byte {
	var obj map[string]json.RawMessage
	if json.Unmarshal(data, &obj) == nil {
		if items, ok := obj["items"]; ok {
			return items
		}
		if content, ok := obj["content"]; ok {
			return content
		}
		if items, ok := obj["pageItems"]; ok {
			return items
		}
	}
	return data
}

func readBody(data, file string) (json.RawMessage, error) {
	var raw []byte
	switch {
	case data != "":
		raw = []byte(data)
	case file != "":
		body, err := os.ReadFile(file)
		if err != nil {
			return nil, err
		}
		raw = body
	default:
		return nil, nil
	}
	if !json.Valid(raw) {
		return nil, fmt.Errorf("请求体不是合法 JSON")
	}
	return json.RawMessage(raw), nil
}
