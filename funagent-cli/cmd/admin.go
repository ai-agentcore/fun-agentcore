package cmd

import (
	"fmt"
	"net/url"

	"github.com/spf13/cobra"
)

var adminCmd = newAdminCmd()

type adminResourceSpec struct {
	use, short, base, idName string
	cols                     []string
}

func newAdminResourceCmd(spec adminResourceSpec) *cobra.Command {
	parent := &cobra.Command{Use: spec.use, Short: spec.short}
	list := &cobra.Command{Use: "list", Short: "列出" + spec.short, RunE: func(cmd *cobra.Command, args []string) error {
		cli, _, err := mustClient()
		if err != nil {
			return err
		}
		query, err := parseQuery(flagQuery)
		if err != nil {
			return err
		}
		data, err := cli.Raw("GET", spec.base, query, nil)
		if err != nil {
			return err
		}
		return render(data, spec.cols)
	}}
	list.Flags().StringArrayVar(&flagQuery, "query", nil, "query 参数 k=v（可重复）")
	get := &cobra.Command{Use: "get <" + spec.idName + ">", Short: "查看" + spec.short, Args: cobra.ExactArgs(1), RunE: func(cmd *cobra.Command, args []string) error {
		cli, _, err := mustClient()
		if err != nil {
			return err
		}
		data, err := cli.Raw("GET", spec.base+"/"+url.PathEscape(args[0]), nil, nil)
		if err != nil {
			return err
		}
		return render(data, nil)
	}}
	parent.AddCommand(list, get)
	parent.AddCommand(bodyCommand("create", "创建"+spec.short, "POST", func(_ []string) (string, error) { return spec.base, nil }, 0))
	parent.AddCommand(&cobra.Command{Use: "delete <" + spec.idName + ">", Short: "删除" + spec.short, Args: cobra.ExactArgs(1), RunE: func(cmd *cobra.Command, args []string) error {
		cli, _, err := mustClient()
		if err != nil {
			return err
		}
		_, err = cli.Raw("DELETE", spec.base+"/"+url.PathEscape(args[0]), nil, nil)
		if err == nil {
			fmt.Println("已删除:", args[0])
		}
		return err
	}})
	return parent
}

func subjectCommands(base, idName string) []*cobra.Command {
	workspaces := &cobra.Command{Use: "workspaces <" + idName + ">", Short: "查看工作空间授权", Args: cobra.ExactArgs(1), RunE: func(cmd *cobra.Command, args []string) error {
		cli, _, err := mustClient()
		if err != nil {
			return err
		}
		data, err := cli.Raw("GET", base+"/"+url.PathEscape(args[0])+"/workspaces", nil, nil)
		if err != nil {
			return err
		}
		return render(data, nil)
	}}
	resources := &cobra.Command{Use: "resources <" + idName + ">", Short: "查看指定工作空间的资源授权", Args: cobra.ExactArgs(1), RunE: func(cmd *cobra.Command, args []string) error {
		cli, _, err := mustClient()
		if err != nil {
			return err
		}
		query, err := parseQuery(flagQuery)
		if err != nil {
			return err
		}
		if query.Get("workspaceId") == "" {
			return fmt.Errorf("需要 --query workspaceId=<id>")
		}
		data, err := cli.Raw("GET", base+"/"+url.PathEscape(args[0])+"/resources", query, nil)
		if err != nil {
			return err
		}
		return render(data, nil)
	}}
	resources.Flags().StringArrayVar(&flagQuery, "query", nil, "query 参数，必须包含 workspaceId=<id>")
	quota := &cobra.Command{Use: "quota <" + idName + "> <workspaceId>", Short: "查看工作空间创建配额", Args: cobra.ExactArgs(2), RunE: func(cmd *cobra.Command, args []string) error {
		cli, _, err := mustClient()
		if err != nil {
			return err
		}
		path := base + "/" + url.PathEscape(args[0]) + "/workspaces/" + url.PathEscape(args[1]) + "/quota"
		data, err := cli.Raw("GET", path, nil, nil)
		if err != nil {
			return err
		}
		return render(data, nil)
	}}
	return []*cobra.Command{
		workspaces,
		bodyCommand("workspaces-set <"+idName+">", "全量更新工作空间直接授权", "PUT", func(args []string) (string, error) { return base + "/" + url.PathEscape(args[0]) + "/workspaces", nil }, 1),
		resources,
		bodyCommand("resources-set <"+idName+">", "全量更新指定工作空间资源授权", "PUT", func(args []string) (string, error) { return base + "/" + url.PathEscape(args[0]) + "/resources", nil }, 1),
		quota,
		bodyCommand("quota-set <"+idName+"> <workspaceId>", "全量更新工作空间创建配额", "PUT", func(args []string) (string, error) {
			return base + "/" + url.PathEscape(args[0]) + "/workspaces/" + url.PathEscape(args[1]) + "/quota", nil
		}, 2),
	}
}

func newAdminCmd() *cobra.Command {
	admin := &cobra.Command{Use: "admin", Short: "管理 API（需管理员登录）"}
	userBase := "/manage/users"
	user := newAdminResourceCmd(adminResourceSpec{use: "user", short: "用户", base: userBase, idName: "userId", cols: []string{"id", "username", "email", "status", "userGroupName"}})
	user.AddCommand(bodyCommand("basic <userId>", "更新用户基本信息", "PATCH", func(args []string) (string, error) { return userBase + "/" + url.PathEscape(args[0]) + "/basic", nil }, 1))
	user.AddCommand(bodyCommand("batch", "批量创建用户", "POST", func(_ []string) (string, error) { return userBase + "/batch", nil }, 0))
	for _, action := range []string{"enable", "disable"} {
		action := action
		user.AddCommand(&cobra.Command{Use: action + " <userId>", Short: action + " 用户", Args: cobra.ExactArgs(1), RunE: func(cmd *cobra.Command, args []string) error {
			cli, _, err := mustClient()
			if err != nil {
				return err
			}
			_, err = cli.Raw("POST", userBase+"/"+url.PathEscape(args[0])+"/"+action, nil, nil)
			return err
		}})
	}
	user.AddCommand(subjectCommands(userBase, "userId")...)
	admin.AddCommand(user)

	groupBase := "/user-groups"
	group := newAdminResourceCmd(adminResourceSpec{use: "usergroup", short: "用户组", base: groupBase, idName: "groupId", cols: []string{"id", "name", "isDefault", "userCount", "createdAt"}})
	group.AddCommand(bodyCommand("basic <groupId>", "更新用户组基本信息", "PUT", func(args []string) (string, error) { return groupBase + "/" + url.PathEscape(args[0]) + "/basic", nil }, 1))
	group.AddCommand(subjectCommands(groupBase, "groupId")...)
	admin.AddCommand(group)
	admin.AddCommand(newAdminKnowledgeBaseCmd())
	return admin
}
