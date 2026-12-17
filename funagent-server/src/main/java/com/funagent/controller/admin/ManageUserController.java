package com.funagent.controller.admin;

import com.funagent.core.annotation.AdminAuth;
import com.funagent.dto.params.agentcore.access.UpdateResourceGrantsParam;
import com.funagent.dto.params.agentcore.access.UpdateUserWorkspaceQuotaParam;
import com.funagent.dto.params.agentcore.access.UpdateWorkspaceGrantsParam;
import com.funagent.dto.params.manageuser.BatchCreateUserParam;
import com.funagent.dto.params.manageuser.CreateUserParam;
import com.funagent.dto.params.manageuser.UpdateUserBasicParam;
import com.funagent.dto.result.agentcore.access.UserWorkspaceQuotaResult;
import com.funagent.dto.result.agentcore.access.WorkspaceGrantResult;
import com.funagent.dto.result.agentcore.access.WorkspaceResourceAuthorizationResult;
import com.funagent.dto.result.usermanager.BatchCreateUserResult;
import com.funagent.dto.result.usermanager.UserDetailResult;
import com.funagent.dto.result.usermanager.UserListItemResult;
import com.funagent.dto.result.common.PageResult;
import com.funagent.core.utils.PageableUtils;
import com.funagent.service.CsvUserImportJobRunner;
import com.funagent.service.AgentCoreAccessControlService;
import com.funagent.service.UserManagerService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@Tag(name = "用户管理", description = "用户基础信息、AgentCore Workspace 授权、资源授权和创建配额")
@RestController
@RequestMapping("/manage/users")
@RequiredArgsConstructor
@AdminAuth
public class ManageUserController {

    private final UserManagerService userManagerService;
    private final CsvUserImportJobRunner csvUserImportJobRunner;
    private final AgentCoreAccessControlService accessControlService;

    @Operation(
            summary = "创建用户",
            description =
                    "创建本地用户，状态默认启用。可选 workspaces/resources/quotas 与独立授权 API 使用同一 DTO，"
                            + "并在同一本地事务中初始化；未传时仅获得用户组继承结果。")
    @PostMapping
    public UserDetailResult createUser(@RequestBody @Valid CreateUserParam param) {
        return userManagerService.createUser(param);
    }

    @Operation(
            summary = "批量创建用户",
            description = "每项只接受 username、email、userGroupId、initialPassword，不初始化 Workspace、资源授权或配额。")
    @PostMapping("/batch")
    public BatchCreateUserResult batchCreateUsers(@RequestBody @Valid BatchCreateUserParam param) {
        return userManagerService.batchCreateUsers(param);
    }

    @Operation(
            summary = "异步 CSV 批量导入用户",
            description =
                    "multipart 字段名 file；支持中文列：用户名、邮箱地址、用户组名称，可选初始密码，按组名复用或自动创建本地组；"
                            + "兼容英文列 username,email,userGroupId,initialPassword（密码可空），ID 必须已存在。立即返回 taskId，"
                            + "进度见 GET /manage/tasks/{taskId}。导入不初始化 Workspace、资源授权或配额。")
    @PostMapping(value = "/import-csv", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Map<String, String> importUsersCsvAsync(@RequestPart("file") MultipartFile file) {
        String taskId = userManagerService.enqueueCsvUserImport(file);
        csvUserImportJobRunner.runAsync(taskId);
        Map<String, String> body = new HashMap<>(2);
        body.put("taskId", taskId);
        return body;
    }

    @Operation(
            summary = "用户列表",
            description = "返回本地用户基础字段；分页参数 pageNumber 从 1 开始。支持 username/email 模糊搜索。Workspace、资源和配额使用独立 API 查询。")
    @GetMapping
    public PageResult<UserListItemResult> listUsers(
            @RequestParam(name = "pageNumber", required = false, defaultValue = "1") Integer pageNumber,
            @RequestParam(name = "pageSize", required = false, defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String username,
            @RequestParam(required = false) String email) {
        return userManagerService.listUsers(
                username, email, PageableUtils.of(pageNumber, pageSize), false);
    }

    @Operation(
            summary = "按用户名查询用户",
            description = "用户名精确匹配，返回与 GET /manage/users/{id} 相同的本地用户详情。")
    @GetMapping("/lookup/by-username")
    public UserDetailResult getUserByUsername(
            @Parameter(description = "用户名", required = true) @RequestParam String username) {
        return userManagerService.getUserByUsername(username);
    }

    @Operation(summary = "用户详情-基本信息")
    @GetMapping("/{id}")
    public UserDetailResult getUserDetail(@PathVariable String id) {
        return userManagerService.getUserDetail(id);
    }

    @Operation(summary = "获取用户在 Workspace 下的资源创建配额")
    @GetMapping("/{id}/workspaces/{workspaceId}/quota")
    public UserWorkspaceQuotaResult getUserQuota(
            @PathVariable String id, @PathVariable String workspaceId) {
        return accessControlService.getUserWorkspaceQuota(id, workspaceId);
    }

    @Operation(
            summary = "用户详情-资源权限",
            description = "查询用户在指定 Workspace、AgentCore 资源类型下的 direct/inherited/effective 权限")
    @GetMapping("/{id}/resources")
    public WorkspaceResourceAuthorizationResult getUserResources(
            @PathVariable String id, @RequestParam String workspaceId) {
        return accessControlService.getUserResources(id, workspaceId);
    }

    @Operation(summary = "用户详情-Workspace 权限", description = "返回 direct/inherited/effective 授权")
    @GetMapping("/{id}/workspaces")
    public List<WorkspaceGrantResult> getUserWorkspaces(@PathVariable String id) {
        return accessControlService.listUserWorkspaces(id);
    }

    @Operation(
            summary = "全量更新用户直接资源授权",
            description = "必须先授权请求体中的 Workspace；按 workspaceId + resourceType 全量覆盖 direct 授权")
    @PutMapping("/{id}/resources")
    public void updateUserResources(
            @PathVariable String id, @RequestBody @Valid UpdateResourceGrantsParam param) {
        accessControlService.replaceUserResources(id, param);
    }

    @Operation(summary = "全量更新用户直接 Workspace 授权")
    @PutMapping("/{id}/workspaces")
    public void updateUserWorkspacesPut(
            @PathVariable String id, @RequestBody @Valid UpdateWorkspaceGrantsParam param) {
        accessControlService.replaceUserWorkspaces(id, param);
    }

    @Operation(summary = "全量更新用户在 Workspace 下的资源创建配额", description = "仅管理员可调用；-1 表示不限，0 表示禁止创建")
    @PutMapping("/{id}/workspaces/{workspaceId}/quota")
    public UserWorkspaceQuotaResult updateUserQuota(
            @PathVariable String id,
            @PathVariable String workspaceId,
            @RequestBody @Valid UpdateUserWorkspaceQuotaParam param) {
        return accessControlService.replaceUserWorkspaceQuota(id, workspaceId, param);
    }

    @Operation(summary = "更新用户基本信息", description = "仅更新用户名、用户组；不可修改邮箱或通过该接口修改授权。")
    @PatchMapping("/{id}/basic")
    public UserDetailResult updateUserBasic(
            @PathVariable String id, @RequestBody @Valid UpdateUserBasicParam param) {
        return userManagerService.updateUserBasic(id, param);
    }

    @Operation(summary = "禁用用户")
    @PostMapping("/{id}/disable")
    public void disableUser(@PathVariable String id) {
        userManagerService.disableUser(id);
    }

    @Operation(summary = "启用用户")
    @PostMapping("/{id}/enable")
    public void enableUser(@PathVariable String id) {
        userManagerService.enableUser(id);
    }

    @Operation(summary = "删除用户")
    @DeleteMapping("/{id}")
    public void deleteUser(@PathVariable String id) {
        userManagerService.deleteUser(id);
    }
}
