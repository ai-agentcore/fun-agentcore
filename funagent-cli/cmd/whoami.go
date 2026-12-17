package cmd

import (
	"encoding/json"
	"fmt"

	"funagent-cli/internal/client"
	"funagent-cli/internal/config"
	"github.com/spf13/cobra"
)

type developerDetail struct {
	ID          string `json:"id"`
	UserName    string `json:"userName"`
	Email       string `json:"email"`
	UserGroupID string `json:"userGroupId"`
	Status      int    `json:"status"`
}

var whoamiCmd = &cobra.Command{
	Use:   "whoami",
	Short: "显示当前登录用户(验证 token 是否有效)",
	RunE: func(cmd *cobra.Command, args []string) error {
		cfg, err := config.Require()
		if err != nil {
			return err
		}
		cli := client.New(cfg.Endpoint, cfg.Token)
		path := "/developer/account"
		if cfg.Role == "admin" {
			path = "/admins"
		}
		data, err := cli.Raw("GET", path, nil, nil)
		if err != nil {
			return err
		}
		if jsonMode() {
			return render(data, nil)
		}
		if cfg.Role == "admin" {
			var admin struct {
				ID       string `json:"adminId"`
				Username string `json:"username"`
			}
			if err := json.Unmarshal(data, &admin); err != nil {
				return err
			}
			fmt.Printf("管理员: %s\nID:     %s\n", admin.Username, admin.ID)
			return nil
		}
		var me developerDetail
		if err := json.Unmarshal(data, &me); err != nil {
			return err
		}
		fmt.Printf("用户名: %s\n邮箱:   %s\nID:     %s\n", me.UserName, me.Email, me.ID)
		return nil
	},
}
