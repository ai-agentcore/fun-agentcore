package cmd

import (
	"bufio"
	"fmt"
	"os"
	"strings"
	"syscall"

	"funagent-cli/internal/client"
	"funagent-cli/internal/config"

	"github.com/spf13/cobra"
	"golang.org/x/term"
)

var (
	loginEndpoint string
	loginRole     string
	loginAccount  string
	loginPassword string
)

var loginCmd = &cobra.Command{
	Use:   "login",
	Short: "登录 funagent-server 并保存 access-token 到 ~/.config/fun/config.yaml",
	Long: "登录 funagent-server 并保存 access-token 到 ~/.config/fun/config.yaml。\n" +
		"通过 --role 指定角色:user(默认,用邮箱登录)或 admin(用用户名登录)。",
	RunE: func(cmd *cobra.Command, args []string) error {
		if loginEndpoint == "" {
			if c, _ := config.Load(); c != nil {
				loginEndpoint = c.Endpoint
			}
		}
		if loginEndpoint == "" {
			return fmt.Errorf("必须指定 --endpoint,例如 --endpoint https://funagent.example.com")
		}

		role := client.Role(strings.ToLower(loginRole))
		if role != client.RoleUser && role != client.RoleAdmin {
			return fmt.Errorf("--role 只能是 user 或 admin,收到: %s", loginRole)
		}

		account := loginAccount
		if account == "" {
			label := "邮箱: "
			if role == client.RoleAdmin {
				label = "用户名: "
			}
			account = prompt(label)
		}
		password := loginPassword
		if password == "" {
			password = promptPassword("密码: ")
		}
		if account == "" || password == "" {
			return fmt.Errorf("账号和密码不能为空")
		}

		token, err := client.Login(loginEndpoint, role, account, password)
		if err != nil {
			return err
		}
		if err := config.Save(&config.Config{
			Endpoint: loginEndpoint,
			Role:     string(role),
			Token:    token,
		}); err != nil {
			return err
		}
		p, _ := config.Path()
		fmt.Printf("登录成功(role=%s),凭证已保存到 %s\n", role, p)
		return nil
	},
}

func init() {
	loginCmd.Flags().StringVar(&loginEndpoint, "endpoint", "", "funagent-server 地址,如 https://funagent.example.com")
	loginCmd.Flags().StringVar(&loginRole, "role", "user", "登录角色:user(邮箱) 或 admin(用户名)")
	loginCmd.Flags().StringVar(&loginAccount, "account", "", "账号:user 为邮箱,admin 为用户名(不填则交互输入)")
	loginCmd.Flags().StringVar(&loginPassword, "password", "", "登录密码(不填则交互输入,更安全)")
}

func prompt(label string) string {
	fmt.Print(label)
	r := bufio.NewReader(os.Stdin)
	line, _ := r.ReadString('\n')
	return strings.TrimSpace(line)
}

func promptPassword(label string) string {
	fmt.Print(label)
	b, err := term.ReadPassword(int(syscall.Stdin))
	fmt.Println()
	if err != nil {
		return ""
	}
	return strings.TrimSpace(string(b))
}
