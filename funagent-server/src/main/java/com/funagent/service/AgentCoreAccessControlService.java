package com.funagent.service;

import com.funagent.dto.params.agentcore.access.UpdateResourceGrantsParam;
import com.funagent.dto.params.agentcore.access.UpdateUserWorkspaceQuotaParam;
import com.funagent.dto.params.agentcore.access.UpdateWorkspaceGrantsParam;
import com.funagent.dto.result.agentcore.access.SystemResourceQuotaDefaultsResult;
import com.funagent.dto.result.agentcore.access.UserWorkspaceQuotaResult;
import com.funagent.dto.result.agentcore.access.WorkspaceGroupQuotaResult;
import com.funagent.dto.result.agentcore.access.WorkspaceGrantResult;
import com.funagent.dto.result.agentcore.access.WorkspaceResourceAuthorizationResult;
import com.funagent.support.enums.AgentCoreResourceType;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;

public interface AgentCoreAccessControlService {

    List<WorkspaceGrantResult> listCurrentUserWorkspaces();

    List<WorkspaceGrantResult> listUserWorkspaces(String userId);

    List<WorkspaceGrantResult> listUserGroupWorkspaces(String userGroupId);

    void replaceUserWorkspaces(String userId, UpdateWorkspaceGrantsParam param);

    void replaceUserGroupWorkspaces(String userGroupId, UpdateWorkspaceGrantsParam param);

    void assertCurrentUserWorkspaceAccess(String workspaceId);

    WorkspaceResourceAuthorizationResult getUserResources(String userId, String workspaceId);

    WorkspaceResourceAuthorizationResult getUserGroupResources(
            String userGroupId, String workspaceId);

    void replaceUserResources(String userId, UpdateResourceGrantsParam param);

    void replaceUserGroupResources(String userGroupId, UpdateResourceGrantsParam param);

    void assertCurrentUserResourceAccess(
            String workspaceId, AgentCoreResourceType resourceType, String resourceId);

    Set<String> getCurrentUserEffectiveResourceIds(
            String workspaceId, AgentCoreResourceType resourceType);

    boolean hasCurrentUserAllResourceAccess(String workspaceId);

    UserWorkspaceQuotaResult getUserWorkspaceQuota(String userId, String workspaceId);

    UserWorkspaceQuotaResult replaceUserWorkspaceQuota(
            String userId, String workspaceId, UpdateUserWorkspaceQuotaParam param);

    UserWorkspaceQuotaResult getCurrentUserWorkspaceQuota(String workspaceId);

    WorkspaceGroupQuotaResult getUserGroupWorkspaceQuota(
            String userGroupId, String workspaceId);

    WorkspaceGroupQuotaResult replaceUserGroupWorkspaceQuota(
            String userGroupId, String workspaceId, UpdateUserWorkspaceQuotaParam param);

    SystemResourceQuotaDefaultsResult getSystemResourceQuotaDefaults();

    SystemResourceQuotaDefaultsResult updateSystemResourceQuotaDefaults(
            UpdateUserWorkspaceQuotaParam param);

    void assertCurrentUserCreateQuota(String workspaceId, AgentCoreResourceType resourceType);

    <T> T createCurrentUserResource(
            String workspaceId,
            AgentCoreResourceType resourceType,
            Supplier<T> creator,
            Function<T, String> resourceId,
            Function<T, String> resourceName);

    void recordCurrentUserCreatedResource(
            String workspaceId,
            AgentCoreResourceType resourceType,
            String resourceId,
            String resourceName);

    void removeResource(
            String workspaceId, AgentCoreResourceType resourceType, String resourceId);
}
