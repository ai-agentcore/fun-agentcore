package com.funagent.controller.admin;

import com.funagent.core.annotation.AdminAuth;
import com.funagent.dto.params.agentcore.access.UpdateResourceGrantsParam;
import com.funagent.dto.params.agentcore.access.UpdateUserWorkspaceQuotaParam;
import com.funagent.dto.params.agentcore.access.UpdateWorkspaceGrantsParam;
import com.funagent.dto.params.usergroup.CreateUserGroupParam;
import com.funagent.dto.params.usergroup.QueryUserGroupParam;
import com.funagent.dto.params.usergroup.UpdateUserGroupBasicParam;
import com.funagent.dto.result.agentcore.access.WorkspaceGrantResult;
import com.funagent.dto.result.agentcore.access.WorkspaceGroupQuotaResult;
import com.funagent.dto.result.agentcore.access.WorkspaceResourceAuthorizationResult;
import com.funagent.dto.result.common.PageResult;
import com.funagent.dto.result.usergroup.UserGroupListItemResult;
import com.funagent.dto.result.usergroup.UserGroupResult;
import com.funagent.service.AgentCoreAccessControlService;
import com.funagent.service.UserGroupService;
import java.util.List;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import javax.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@Tag(name = "用户组管理", description = "提供用户组的创建、更新、删除、查询等管理功能")
@RestController
@RequestMapping("/user-groups")
@RequiredArgsConstructor
@Validated
@AdminAuth
public class UserGroupController {

    private final UserGroupService userGroupService;
    private final AgentCoreAccessControlService accessControlService;

    @Operation(
            summary = "创建用户组",
            description =
                    "创建本地用户组。可选 workspaces/resources/quotas 与独立授权 API 使用同一 DTO，"
                            + "并在同一本地事务中初始化。")
    @PostMapping
    @AdminAuth
    public UserGroupResult createUserGroup(@RequestBody @Valid CreateUserGroupParam param) {
        return userGroupService.createUserGroup(param);
    }

    @Operation(
            summary = "获取用户组列表",
            description = "返回本地用户组基础字段；Workspace、资源授权和 Workspace 配额通过独立 API 查询。")
    @GetMapping
    @AdminAuth
    public PageResult<UserGroupListItemResult> listUserGroups(
            QueryUserGroupParam param, Pageable pageable) {
        return userGroupService.listUserGroups(param, pageable);
    }

    @Operation(
            summary = "按名称查询用户组",
            description = "用户组名称精确匹配（与数据库中 name 一致，区分大小写）。返回与 GET /user-groups/{id} 相同，data.id 即 userGroupId。")
    @GetMapping("/lookup/by-name")
    @AdminAuth
    public UserGroupResult getUserGroupByName(
            @Parameter(description = "用户组名称", required = true) @RequestParam String name) {
        return userGroupService.getUserGroupByName(name);
    }

    @Operation(summary = "获取用户组详情")
    @GetMapping("/{id}")
    @AdminAuth
    public UserGroupResult getUserGroup(@PathVariable String id) {
        return userGroupService.getUserGroup(id);
    }

    @Operation(
            summary = "获取用户组资源授权",
            description = "查询用户组在指定 Workspace、AgentCore 资源类型下的直接授权")
    @GetMapping("/{id}/resources")
    @AdminAuth
    public WorkspaceResourceAuthorizationResult getUserGroupResources(
            @PathVariable String id, @RequestParam String workspaceId) {
        return accessControlService.getUserGroupResources(id, workspaceId);
    }

    @Operation(summary = "获取用户组 Workspace 授权")
    @GetMapping("/{id}/workspaces")
    @AdminAuth
    public List<WorkspaceGrantResult> getUserGroupWorkspaces(@PathVariable String id) {
        return accessControlService.listUserGroupWorkspaces(id);
    }

    @Operation(
            summary = "全量更新用户组资源授权",
            description = "必须先授权请求体中的 Workspace；按 workspaceId + resourceType 全量覆盖")
    @PutMapping("/{id}/resources")
    @AdminAuth
    public void updateUserGroupResource(
            @PathVariable String id, @RequestBody @Valid UpdateResourceGrantsParam param) {
        accessControlService.replaceUserGroupResources(id, param);
    }

    @Operation(
            summary = "更新用户组基本信息",
            description = "仅更新名称、描述和系统默认用户组标记；不通过该接口修改 Workspace 或资源授权。")
    @PutMapping("/{id}/basic")
    @AdminAuth
    public UserGroupResult updateUserGroupBasic(
            @PathVariable String id, @RequestBody @Valid UpdateUserGroupBasicParam param) {
        return userGroupService.updateUserGroupBasic(id, param);
    }

    @Operation(summary = "全量更新用户组 Workspace 授权")
    @PutMapping("/{id}/workspaces")
    @AdminAuth
    public void updateUserGroupWorkspaces(
            @PathVariable String id, @RequestBody @Valid UpdateWorkspaceGrantsParam param) {
        accessControlService.replaceUserGroupWorkspaces(id, param);
    }

    @Operation(summary = "获取用户组在 Workspace 下的成员默认配额")
    @GetMapping("/{id}/workspaces/{workspaceId}/quota")
    @AdminAuth
    public WorkspaceGroupQuotaResult getUserGroupQuota(
            @PathVariable String id, @PathVariable String workspaceId) {
        return accessControlService.getUserGroupWorkspaceQuota(id, workspaceId);
    }

    @Operation(summary = "全量更新用户组在 Workspace 下的成员默认配额")
    @PutMapping("/{id}/workspaces/{workspaceId}/quota")
    @AdminAuth
    public WorkspaceGroupQuotaResult updateUserGroupQuota(
            @PathVariable String id,
            @PathVariable String workspaceId,
            @RequestBody @Valid UpdateUserWorkspaceQuotaParam param) {
        return accessControlService.replaceUserGroupWorkspaceQuota(id, workspaceId, param);
    }

    @Operation(summary = "删除用户组")
    @DeleteMapping("/{id}")
    @AdminAuth
    public void deleteUserGroup(@PathVariable String id) {
        userGroupService.deleteUserGroup(id);
    }
}
