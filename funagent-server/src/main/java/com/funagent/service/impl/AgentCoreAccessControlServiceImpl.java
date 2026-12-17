package com.funagent.service.impl;

import com.funagent.core.exception.BusinessException;
import com.funagent.core.exception.ErrorCode;
import com.funagent.core.security.ContextHolder;
import com.funagent.dto.params.agentcore.access.SelectedResourceDetail;
import com.funagent.dto.params.agentcore.access.SelectedWorkspaceResources;
import com.funagent.dto.params.agentcore.access.UpdateResourceGrantsParam;
import com.funagent.dto.params.agentcore.access.UpdateUserWorkspaceQuotaParam;
import com.funagent.dto.params.agentcore.access.UpdateWorkspaceGrantsParam;
import com.funagent.dto.result.agentcore.access.AccessGrantView;
import com.funagent.dto.result.agentcore.access.InheritedAccessGrantView;
import com.funagent.dto.result.agentcore.access.InheritedWorkspaceResourceScopeView;
import com.funagent.dto.result.agentcore.access.SystemResourceQuotaDefaultsResult;
import com.funagent.dto.result.agentcore.access.UserWorkspaceQuotaResult;
import com.funagent.dto.result.agentcore.access.WorkspaceGrantResult;
import com.funagent.dto.result.agentcore.access.WorkspaceGroupQuotaResult;
import com.funagent.dto.result.agentcore.access.WorkspaceResourceAuthorizationResult;
import com.funagent.dto.result.agentcore.access.WorkspaceResourceScopeView;
import com.funagent.entity.SystemResourceQuotaDefault;
import com.funagent.entity.User;
import com.funagent.entity.UserExtraResource;
import com.funagent.entity.UserExtraWorkspace;
import com.funagent.entity.UserGroup;
import com.funagent.entity.UserGroupResource;
import com.funagent.entity.UserGroupWorkspace;
import com.funagent.entity.UserGroupWorkspaceQuota;
import com.funagent.entity.UserWorkspaceQuota;
import com.funagent.repository.AgentCoreResourceOwnershipRepository;
import com.funagent.repository.SystemResourceQuotaDefaultRepository;
import com.funagent.repository.UserExtraResourceRepository;
import com.funagent.repository.UserExtraWorkspaceRepository;
import com.funagent.repository.UserGroupRepository;
import com.funagent.repository.UserGroupResourceRepository;
import com.funagent.repository.UserGroupWorkspaceQuotaRepository;
import com.funagent.repository.UserGroupWorkspaceRepository;
import com.funagent.repository.UserRepository;
import com.funagent.repository.UserWorkspaceQuotaRepository;
import com.funagent.service.AgentCoreAccessControlService;
import com.funagent.support.enums.AgentCoreResourceType;
import com.funagent.support.enums.WorkspaceAccessMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class AgentCoreAccessControlServiceImpl implements AgentCoreAccessControlService {

    private static final long DEFAULT_DENY = 0L;

    private final ContextHolder contextHolder;
    private final UserRepository userRepository;
    private final UserGroupRepository userGroupRepository;
    private final UserExtraWorkspaceRepository userExtraWorkspaceRepository;
    private final UserGroupWorkspaceRepository userGroupWorkspaceRepository;
    private final UserExtraResourceRepository userExtraResourceRepository;
    private final UserGroupResourceRepository userGroupResourceRepository;
    private final UserWorkspaceQuotaRepository userWorkspaceQuotaRepository;
    private final UserGroupWorkspaceQuotaRepository userGroupWorkspaceQuotaRepository;
    private final SystemResourceQuotaDefaultRepository systemQuotaRepository;
    private final AgentCoreResourceOwnershipRepository ownershipRepository;
    private final AgentCoreResourceRegistrationService resourceRegistrationService;

    @Override
    @Transactional(readOnly = true)
    public List<WorkspaceGrantResult> listCurrentUserWorkspaces() {
        return listUserWorkspaces(contextHolder.getUser());
    }

    @Override
    @Transactional(readOnly = true)
    public List<WorkspaceGrantResult> listUserWorkspaces(String userId) {
        User user = requireUser(userId);
        Map<String, UserExtraWorkspace> direct = userExtraWorkspaceRepository
                .findByUserIdOrderByIdAsc(userId)
                .stream()
                .collect(Collectors.toMap(
                        UserExtraWorkspace::getWorkspaceId, row -> row, (left, right) -> right));
        Map<String, UserGroupWorkspace> inherited = userGroupWorkspaceRepository
                .findByUserGroupId(user.getUserGroupId())
                .stream()
                .collect(Collectors.toMap(
                        UserGroupWorkspace::getWorkspaceId, row -> row, (left, right) -> right));
        Set<String> workspaceIds = new LinkedHashSet<>(direct.keySet());
        workspaceIds.addAll(inherited.keySet());
        String groupName = userGroupRepository
                .findById(user.getUserGroupId())
                .map(UserGroup::getName)
                .orElse(null);
        return workspaceIds.stream()
                .map(workspaceId -> buildUserWorkspaceResult(
                        user, groupName, workspaceId, direct.get(workspaceId), inherited.get(workspaceId)))
                .sorted(Comparator.comparing(WorkspaceGrantResult::getWorkspaceId))
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<WorkspaceGrantResult> listUserGroupWorkspaces(String userGroupId) {
        requireUserGroup(userGroupId);
        return userGroupWorkspaceRepository.findByUserGroupId(userGroupId).stream()
                .map(row -> buildGroupWorkspaceResult(row))
                .sorted(Comparator.comparing(WorkspaceGrantResult::getWorkspaceId))
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public void replaceUserWorkspaces(String userId, UpdateWorkspaceGrantsParam param) {
        User user = requireUser(userId);
        List<WorkspaceInput> items = normalizeWorkspaces(param);
        List<UserExtraWorkspace> existing = userExtraWorkspaceRepository.findByUserIdOrderByIdAsc(userId);
        Map<String, UserExtraWorkspace> remaining = existing.stream()
                .collect(Collectors.toMap(
                        UserExtraWorkspace::getWorkspaceId,
                        Function.identity(),
                        (left, right) -> right,
                        LinkedHashMap::new));
        LocalDateTime now = LocalDateTime.now();
        List<UserExtraWorkspace> toSave = new ArrayList<>();
        for (WorkspaceInput item : items) {
            UserExtraWorkspace row = remaining.remove(item.workspaceId);
            if (row == null) {
                String workspaceName = firstText(item.workspaceName, item.workspaceId);
                toSave.add(UserExtraWorkspace.builder()
                        .userId(userId)
                        .workspaceId(item.workspaceId)
                        .workspaceName(workspaceName)
                        .accessMode(item.accessMode.name())
                        .createdAt(now)
                        .updatedAt(now)
                        .build());
                continue;
            }
            boolean changed = false;
            if (item.workspaceName != null
                    && !Objects.equals(row.getWorkspaceName(), item.workspaceName)) {
                row.setWorkspaceName(item.workspaceName);
                changed = true;
            }
            if (!Objects.equals(normalizeMode(row.getAccessMode()), item.accessMode)) {
                row.setAccessMode(item.accessMode.name());
                changed = true;
            }
            if (row.getCreatedAt() == null) {
                row.setCreatedAt(now);
                changed = true;
            }
            if (changed) {
                row.setUpdatedAt(now);
                toSave.add(row);
            }
        }
        if (!toSave.isEmpty()) {
            userExtraWorkspaceRepository.saveAll(toSave);
        }
        Set<String> removedIds = new LinkedHashSet<>(remaining.keySet());
        if (!remaining.isEmpty()) {
            userExtraWorkspaceRepository.deleteAll(remaining.values());
        }
        removedIds.stream()
                .filter(workspaceId -> !userGroupWorkspaceRepository.existsByUserGroupIdAndWorkspaceId(
                        user.getUserGroupId(), workspaceId))
                .forEach(workspaceId -> {
                    userExtraResourceRepository.deleteByUserIdAndWorkspaceId(userId, workspaceId);
                    userWorkspaceQuotaRepository.deleteByUserIdAndWorkspaceId(userId, workspaceId);
                });
    }

    @Override
    @Transactional
    public void replaceUserGroupWorkspaces(String userGroupId, UpdateWorkspaceGrantsParam param) {
        requireUserGroup(userGroupId);
        List<WorkspaceInput> items = normalizeWorkspaces(param);
        Map<String, UserGroupWorkspace> remaining = userGroupWorkspaceRepository
                .findByUserGroupId(userGroupId)
                .stream()
                .collect(Collectors.toMap(
                        UserGroupWorkspace::getWorkspaceId,
                        Function.identity(),
                        (left, right) -> right,
                        LinkedHashMap::new));
        LocalDateTime now = LocalDateTime.now();
        List<UserGroupWorkspace> toSave = new ArrayList<>();
        for (WorkspaceInput item : items) {
            UserGroupWorkspace row = remaining.remove(item.workspaceId);
            if (row == null) {
                String workspaceName = firstText(item.workspaceName, item.workspaceId);
                toSave.add(UserGroupWorkspace.builder()
                        .userGroupId(userGroupId)
                        .workspaceId(item.workspaceId)
                        .workspaceName(workspaceName)
                        .accessMode(item.accessMode.name())
                        .createdAt(now)
                        .updatedAt(now)
                        .build());
                continue;
            }
            boolean changed = false;
            if (item.workspaceName != null
                    && !Objects.equals(row.getWorkspaceName(), item.workspaceName)) {
                row.setWorkspaceName(item.workspaceName);
                changed = true;
            }
            if (!Objects.equals(normalizeMode(row.getAccessMode()), item.accessMode)) {
                row.setAccessMode(item.accessMode.name());
                changed = true;
            }
            if (row.getCreatedAt() == null) {
                row.setCreatedAt(now);
                changed = true;
            }
            if (changed) {
                row.setUpdatedAt(now);
                toSave.add(row);
            }
        }
        if (!toSave.isEmpty()) {
            userGroupWorkspaceRepository.saveAll(toSave);
        }
        Set<String> removedIds = new LinkedHashSet<>(remaining.keySet());
        if (!remaining.isEmpty()) {
            userGroupWorkspaceRepository.deleteAll(remaining.values());
        }
        removedIds.forEach(workspaceId -> {
            userGroupResourceRepository.deleteByUserGroupIdAndWorkspaceId(userGroupId, workspaceId);
            userGroupWorkspaceQuotaRepository.deleteByUserGroupIdAndWorkspaceId(
                    userGroupId, workspaceId);
        });
    }

    @Override
    @Transactional(readOnly = true)
    public void assertCurrentUserWorkspaceAccess(String workspaceId) {
        User user = requireUser(contextHolder.getUser());
        String normalized = requireText(workspaceId, "workspaceId");
        requireCurrentUserWorkspaceMode(user, normalized);
    }

    @Override
    @Transactional(readOnly = true)
    public WorkspaceResourceAuthorizationResult getUserResources(
            String userId, String workspaceId) {
        User user = requireUser(userId);
        String normalizedWorkspaceId = requireText(workspaceId, "workspaceId");
        WorkspaceAccessMode mode = requireUserWorkspaceMode(user, normalizedWorkspaceId);
        UserExtraWorkspace directWorkspace = userExtraWorkspaceRepository
                .findFirstByUserIdAndWorkspaceId(userId, normalizedWorkspaceId)
                .orElse(null);
        UserGroupWorkspace groupWorkspace = userGroupWorkspaceRepository
                .findFirstByUserGroupIdAndWorkspaceId(user.getUserGroupId(), normalizedWorkspaceId)
                .orElse(null);
        SelectedWorkspaceResources directResources = resourcesFromUserRows(
                userExtraResourceRepository
                        .findByUserIdAndWorkspaceIdOrderByResourceKindAscResourceIdAsc(
                                userId, normalizedWorkspaceId));
        SelectedWorkspaceResources inheritedResources = resourcesFromGroupRows(
                userGroupResourceRepository
                        .findByUserGroupIdAndWorkspaceIdOrderByResourceKindAscResourceIdAsc(
                                user.getUserGroupId(), normalizedWorkspaceId));
        List<InheritedWorkspaceResourceScopeView> inherited = new ArrayList<>();
        if (groupWorkspace != null) {
            inherited.add(InheritedWorkspaceResourceScopeView.builder()
                    .userGroupId(user.getUserGroupId())
                    .userGroupName(userGroupRepository
                            .findById(user.getUserGroupId())
                            .map(UserGroup::getName)
                            .orElse(null))
                    .accessMode(normalizeMode(groupWorkspace.getAccessMode()).name())
                    .selectedResources(inheritedResources)
                    .build());
        }
        SelectedWorkspaceResources effectiveResources = mode == WorkspaceAccessMode.ALL
                ? emptyResources()
                : mergeResources(directResources, inheritedResources);
        return WorkspaceResourceAuthorizationResult.builder()
                .workspaceId(normalizedWorkspaceId)
                .direct(directWorkspace == null
                        ? null
                        : WorkspaceResourceScopeView.builder()
                                .accessMode(normalizeMode(directWorkspace.getAccessMode()).name())
                                .selectedResources(directResources)
                                .build())
                .inherited(inherited)
                .effective(WorkspaceResourceScopeView.builder()
                        .accessMode(mode.name())
                        .selectedResources(effectiveResources)
                        .build())
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public WorkspaceResourceAuthorizationResult getUserGroupResources(
            String userGroupId, String workspaceId) {
        requireUserGroup(userGroupId);
        String normalizedWorkspaceId = requireText(workspaceId, "workspaceId");
        UserGroupWorkspace workspace = requireGroupWorkspace(userGroupId, normalizedWorkspaceId);
        WorkspaceAccessMode mode = normalizeMode(workspace.getAccessMode());
        SelectedWorkspaceResources selected = resourcesFromGroupRows(
                userGroupResourceRepository
                        .findByUserGroupIdAndWorkspaceIdOrderByResourceKindAscResourceIdAsc(
                                userGroupId, normalizedWorkspaceId));
        WorkspaceResourceScopeView view = WorkspaceResourceScopeView.builder()
                .accessMode(mode.name())
                .selectedResources(mode == WorkspaceAccessMode.ALL ? emptyResources() : selected)
                .build();
        return WorkspaceResourceAuthorizationResult.builder()
                .workspaceId(normalizedWorkspaceId)
                .direct(view)
                .inherited(List.of())
                .effective(view)
                .build();
    }

    @Override
    @Transactional
    public void replaceUserResources(String userId, UpdateResourceGrantsParam param) {
        User user = requireUser(userId);
        String workspaceId = requireText(param == null ? null : param.getWorkspaceId(), "workspaceId");
        if (requireUserWorkspaceMode(user, workspaceId) == WorkspaceAccessMode.ALL) {
            throw new BusinessException(
                    ErrorCode.INVALID_PARAMETER, "effective accessMode=ALL 时不能提交 selectedResources");
        }
        Map<AgentCoreResourceType, Set<String>> resources = normalizeResources(param.getSelectedResources());
        List<UserExtraResource> existingRows = userExtraResourceRepository
                .findByUserIdAndWorkspaceIdOrderByResourceKindAscResourceIdAsc(userId, workspaceId);
        List<ResolvedResource> resolvedResources = resolveSubmittedResources(
                resources, param.getResourceDetails(), resolvedResourcesFromUserRows(existingRows));
        String workspaceName = userWorkspaceName(user, workspaceId);
        userExtraResourceRepository.deleteByUserIdAndWorkspaceId(userId, workspaceId);
        userExtraResourceRepository.flush();
        userExtraResourceRepository.saveAll(
                buildUserResourceRows(userId, workspaceId, workspaceName, resolvedResources));
    }

    @Override
    @Transactional
    public void replaceUserGroupResources(String userGroupId, UpdateResourceGrantsParam param) {
        requireUserGroup(userGroupId);
        String workspaceId = requireText(param == null ? null : param.getWorkspaceId(), "workspaceId");
        UserGroupWorkspace workspace = requireGroupWorkspace(userGroupId, workspaceId);
        if (normalizeMode(workspace.getAccessMode()) == WorkspaceAccessMode.ALL) {
            throw new BusinessException(
                    ErrorCode.INVALID_PARAMETER, "accessMode=ALL 时不能提交 selectedResources");
        }
        Map<AgentCoreResourceType, Set<String>> resources = normalizeResources(param.getSelectedResources());
        List<UserGroupResource> existingRows = userGroupResourceRepository
                .findByUserGroupIdAndWorkspaceIdOrderByResourceKindAscResourceIdAsc(
                        userGroupId, workspaceId);
        List<ResolvedResource> resolvedResources = resolveSubmittedResources(
                resources, param.getResourceDetails(), resolvedResourcesFromGroupRows(existingRows));
        String workspaceName = workspace.getWorkspaceName();
        userGroupResourceRepository.deleteByUserGroupIdAndWorkspaceId(userGroupId, workspaceId);
        userGroupResourceRepository.flush();
        userGroupResourceRepository.saveAll(
                buildGroupResourceRows(userGroupId, workspaceId, workspaceName, resolvedResources));
    }

    @Override
    @Transactional(readOnly = true)
    public void assertCurrentUserResourceAccess(
            String workspaceId, AgentCoreResourceType resourceType, String resourceId) {
        String normalizedWorkspaceId = requireText(workspaceId, "workspaceId");
        String normalizedResourceId = requireText(resourceId, "resourceId");
        User user = requireUser(contextHolder.getUser());
        WorkspaceAccessMode mode = requireCurrentUserWorkspaceMode(user, normalizedWorkspaceId);
        if (mode == WorkspaceAccessMode.ALL) {
            return;
        }
        boolean allowed;
        if (isNameAddressed(resourceType)) {
            allowed = userExtraResourceRepository
                            .existsByUserIdAndWorkspaceIdAndResourceKindAndResourceName(
                                    user.getId(), normalizedWorkspaceId, resourceType.value(), normalizedResourceId)
                    || userGroupResourceRepository
                            .existsByUserGroupIdAndWorkspaceIdAndResourceKindAndResourceName(
                                    user.getUserGroupId(),
                                    normalizedWorkspaceId,
                                    resourceType.value(),
                                    normalizedResourceId)
                    // 兼容旧数据：MemoryStore/Skill 曾将名称存入 resource_id。
                    || userExtraResourceRepository
                            .existsByUserIdAndWorkspaceIdAndResourceKindAndResourceId(
                                    user.getId(), normalizedWorkspaceId, resourceType.value(), normalizedResourceId)
                    || userGroupResourceRepository
                            .existsByUserGroupIdAndWorkspaceIdAndResourceKindAndResourceId(
                                    user.getUserGroupId(),
                                    normalizedWorkspaceId,
                                    resourceType.value(),
                                    normalizedResourceId);
        } else {
            allowed = userExtraResourceRepository
                            .existsByUserIdAndWorkspaceIdAndResourceKindAndResourceId(
                                    user.getId(), normalizedWorkspaceId, resourceType.value(), normalizedResourceId)
                    || userGroupResourceRepository
                            .existsByUserGroupIdAndWorkspaceIdAndResourceKindAndResourceId(
                                    user.getUserGroupId(),
                                    normalizedWorkspaceId,
                                    resourceType.value(),
                                    normalizedResourceId);
        }
        if (!allowed) {
            throw new BusinessException(
                    ErrorCode.FORBIDDEN,
                    "未获得资源权限：" + resourceType.displayName() + "/" + normalizedResourceId);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Set<String> getCurrentUserEffectiveResourceIds(
            String workspaceId, AgentCoreResourceType resourceType) {
        String normalizedWorkspaceId = requireText(workspaceId, "workspaceId");
        User user = requireUser(contextHolder.getUser());
        requireCurrentUserWorkspaceMode(user, normalizedWorkspaceId);
        Set<String> ids = userExtraResourceRepository
                .findByUserIdAndWorkspaceIdAndResourceKindOrderByIdAsc(
                        user.getId(), normalizedWorkspaceId, resourceType.value())
                .stream()
                .map(row -> resourceAccessKey(
                        resourceType, row.getResourceId(), row.getResourceName()))
                .collect(Collectors.toCollection(LinkedHashSet::new));
        userGroupResourceRepository
                .findByUserGroupIdAndWorkspaceIdAndResourceKind(
                        user.getUserGroupId(), normalizedWorkspaceId, resourceType.value())
                .stream()
                .map(row -> resourceAccessKey(
                        resourceType, row.getResourceId(), row.getResourceName()))
                .forEach(ids::add);
        return ids;
    }

    @Override
    @Transactional(readOnly = true)
    public boolean hasCurrentUserAllResourceAccess(String workspaceId) {
        User user = requireUser(contextHolder.getUser());
        return requireCurrentUserWorkspaceMode(user, requireText(workspaceId, "workspaceId"))
                == WorkspaceAccessMode.ALL;
    }

    @Override
    @Transactional(readOnly = true)
    public UserWorkspaceQuotaResult getUserWorkspaceQuota(String userId, String workspaceId) {
        User user = requireUser(userId);
        String normalizedWorkspaceId = requireText(workspaceId, "workspaceId");
        requireUserWorkspaceMode(user, normalizedWorkspaceId);
        Map<AgentCoreResourceType, Long> direct = userWorkspaceQuotaRepository
                .findByUserIdAndWorkspaceIdOrderByResourceTypeAsc(userId, normalizedWorkspaceId)
                .stream()
                .collect(Collectors.toMap(
                        row -> AgentCoreResourceType.parse(row.getResourceType()),
                        UserWorkspaceQuota::getLimitValue,
                        (left, right) -> right,
                        () -> new EnumMap<>(AgentCoreResourceType.class)));
        Map<AgentCoreResourceType, Long> group = groupLimits(user, normalizedWorkspaceId);
        Map<AgentCoreResourceType, Long> system = systemLimits();
        List<UserWorkspaceQuotaResult.ResourceQuota> items = new ArrayList<>();
        for (AgentCoreResourceType type : AgentCoreResourceType.values()) {
            Long directLimit = direct.get(type);
            Long groupLimit = group.get(type);
            long systemLimit = system.getOrDefault(type, DEFAULT_DENY);
            long limit = directLimit != null ? directLimit : groupLimit != null ? groupLimit : systemLimit;
            String source = directLimit != null ? "USER" : groupLimit != null ? "USER_GROUP" : "SYSTEM";
            long used = ownershipRepository.countByUserIdAndWorkspaceIdAndResourceType(
                    userId, normalizedWorkspaceId, type.value());
            items.add(UserWorkspaceQuotaResult.ResourceQuota.builder()
                    .resourceType(type.value())
                    .directLimit(directLimit)
                    .groupLimit(groupLimit)
                    .systemDefaultLimit(systemLimit)
                    .limit(limit)
                    .source(source)
                    .used(used)
                    .remaining(limit < 0 ? -1L : Math.max(0, limit - used))
                    .build());
        }
        return UserWorkspaceQuotaResult.builder()
                .userId(userId)
                .workspaceId(normalizedWorkspaceId)
                .items(items)
                .build();
    }

    @Override
    @Transactional
    public UserWorkspaceQuotaResult replaceUserWorkspaceQuota(
            String userId, String workspaceId, UpdateUserWorkspaceQuotaParam param) {
        User user = requireUser(userId);
        String normalizedWorkspaceId = requireText(workspaceId, "workspaceId");
        requireUserWorkspaceMode(user, normalizedWorkspaceId);
        Map<AgentCoreResourceType, Long> limits = normalizeQuotaItems(param);
        userWorkspaceQuotaRepository.deleteByUserIdAndWorkspaceId(userId, normalizedWorkspaceId);
        userWorkspaceQuotaRepository.flush();
        LocalDateTime now = LocalDateTime.now();
        userWorkspaceQuotaRepository.saveAll(limits.entrySet().stream()
                .map(entry -> UserWorkspaceQuota.builder()
                        .userId(userId)
                        .workspaceId(normalizedWorkspaceId)
                        .resourceType(entry.getKey().value())
                        .limitValue(entry.getValue())
                        .createdAt(now)
                        .updatedAt(now)
                        .build())
                .collect(Collectors.toList()));
        return getUserWorkspaceQuota(userId, normalizedWorkspaceId);
    }

    @Override
    @Transactional(readOnly = true)
    public UserWorkspaceQuotaResult getCurrentUserWorkspaceQuota(String workspaceId) {
        User user = requireUser(contextHolder.getUser());
        String normalizedWorkspaceId = requireText(workspaceId, "workspaceId");
        requireCurrentUserWorkspaceMode(user, normalizedWorkspaceId);
        return getUserWorkspaceQuota(user.getId(), normalizedWorkspaceId);
    }

    @Override
    @Transactional(readOnly = true)
    public WorkspaceGroupQuotaResult getUserGroupWorkspaceQuota(
            String userGroupId, String workspaceId) {
        requireUserGroup(userGroupId);
        String normalizedWorkspaceId = requireText(workspaceId, "workspaceId");
        requireGroupWorkspace(userGroupId, normalizedWorkspaceId);
        Map<AgentCoreResourceType, Long> group = userGroupWorkspaceQuotaRepository
                .findByUserGroupIdAndWorkspaceIdOrderByResourceTypeAsc(
                        userGroupId, normalizedWorkspaceId)
                .stream()
                .collect(Collectors.toMap(
                        row -> AgentCoreResourceType.parse(row.getResourceType()),
                        UserGroupWorkspaceQuota::getLimitValue,
                        (left, right) -> right,
                        () -> new EnumMap<>(AgentCoreResourceType.class)));
        Map<AgentCoreResourceType, Long> system = systemLimits();
        List<WorkspaceGroupQuotaResult.ResourceQuota> items = new ArrayList<>();
        for (AgentCoreResourceType type : AgentCoreResourceType.values()) {
            Long groupLimit = group.get(type);
            long systemLimit = system.getOrDefault(type, DEFAULT_DENY);
            items.add(WorkspaceGroupQuotaResult.ResourceQuota.builder()
                    .resourceType(type.value())
                    .groupLimit(groupLimit)
                    .systemDefaultLimit(systemLimit)
                    .limit(groupLimit == null ? systemLimit : groupLimit)
                    .source(groupLimit == null ? "SYSTEM" : "USER_GROUP")
                    .build());
        }
        return WorkspaceGroupQuotaResult.builder()
                .userGroupId(userGroupId)
                .workspaceId(normalizedWorkspaceId)
                .items(items)
                .build();
    }

    @Override
    @Transactional
    public WorkspaceGroupQuotaResult replaceUserGroupWorkspaceQuota(
            String userGroupId, String workspaceId, UpdateUserWorkspaceQuotaParam param) {
        requireUserGroup(userGroupId);
        String normalizedWorkspaceId = requireText(workspaceId, "workspaceId");
        requireGroupWorkspace(userGroupId, normalizedWorkspaceId);
        Map<AgentCoreResourceType, Long> limits = normalizeQuotaItems(param);
        userGroupWorkspaceQuotaRepository.deleteByUserGroupIdAndWorkspaceId(
                userGroupId, normalizedWorkspaceId);
        userGroupWorkspaceQuotaRepository.flush();
        LocalDateTime now = LocalDateTime.now();
        userGroupWorkspaceQuotaRepository.saveAll(limits.entrySet().stream()
                .map(entry -> UserGroupWorkspaceQuota.builder()
                        .userGroupId(userGroupId)
                        .workspaceId(normalizedWorkspaceId)
                        .resourceType(entry.getKey().value())
                        .limitValue(entry.getValue())
                        .createdAt(now)
                        .updatedAt(now)
                        .build())
                .collect(Collectors.toList()));
        return getUserGroupWorkspaceQuota(userGroupId, normalizedWorkspaceId);
    }

    @Override
    @Transactional(readOnly = true)
    public SystemResourceQuotaDefaultsResult getSystemResourceQuotaDefaults() {
        Map<AgentCoreResourceType, Long> limits = systemLimits();
        return SystemResourceQuotaDefaultsResult.builder()
                .items(java.util.Arrays.stream(AgentCoreResourceType.values())
                        .map(type -> SystemResourceQuotaDefaultsResult.Item.builder()
                                .resourceType(type.value())
                                .limit(limits.getOrDefault(type, DEFAULT_DENY))
                                .build())
                        .collect(Collectors.toList()))
                .build();
    }

    @Override
    @Transactional
    public SystemResourceQuotaDefaultsResult updateSystemResourceQuotaDefaults(
            UpdateUserWorkspaceQuotaParam param) {
        Map<AgentCoreResourceType, Long> updates = normalizeQuotaItems(param);
        LocalDateTime now = LocalDateTime.now();
        updates.forEach((type, limit) -> {
            SystemResourceQuotaDefault row = systemQuotaRepository
                    .findByResourceType(type.value())
                    .orElseGet(() -> SystemResourceQuotaDefault.builder()
                            .resourceType(type.value())
                            .createdAt(now)
                            .build());
            row.setLimitValue(limit);
            row.setUpdatedAt(now);
            systemQuotaRepository.save(row);
        });
        return getSystemResourceQuotaDefaults();
    }

    @Override
    @Transactional(readOnly = true)
    public void assertCurrentUserCreateQuota(
            String workspaceId, AgentCoreResourceType resourceType) {
        UserWorkspaceQuotaResult result = getCurrentUserWorkspaceQuota(workspaceId);
        UserWorkspaceQuotaResult.ResourceQuota quota = result.getItems().stream()
                .filter(item -> item.getResourceType().equals(resourceType.value()))
                .findFirst()
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.INTERNAL_ERROR, "缺少资源配额默认值：" + resourceType.displayName()));
        if (quota.getLimit() >= 0 && quota.getUsed() >= quota.getLimit()) {
            throw new BusinessException(
                    ErrorCode.CONFLICT,
                    "创建配额已用尽：workspaceId=" + workspaceId
                            + ", resourceType=" + resourceType.displayName()
                            + ", limit=" + quota.getLimit());
        }
    }

    @Override
    public <T> T createCurrentUserResource(
            String workspaceId,
            AgentCoreResourceType resourceType,
            Supplier<T> creator,
            Function<T, String> resourceId,
            Function<T, String> resourceName) {
        // Check the local creation quota, call the platform outside a database transaction,
        // then persist local bookkeeping in a separate short transaction.
        assertCurrentUserCreateQuota(workspaceId, resourceType);
        T created = creator.get();
        if (created == null) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "AgentCore 创建接口未返回资源");
        }
        recordCurrentUserCreatedResource(
                workspaceId,
                resourceType,
                resourceId.apply(created),
                resourceName == null ? null : resourceName.apply(created));
        return created;
    }

    @Override
    public void recordCurrentUserCreatedResource(
            String workspaceId,
            AgentCoreResourceType resourceType,
            String resourceId,
            String resourceName) {
        String normalizedWorkspaceId = requireText(workspaceId, "workspaceId");
        String normalizedResourceId = requireText(resourceId, "resourceId");
        User user = requireUser(contextHolder.getUser());
        WorkspaceAccessMode mode = requireCurrentUserWorkspaceMode(user, normalizedWorkspaceId);
        resourceRegistrationService.recordCreatedResource(
                user.getId(),
                normalizedWorkspaceId,
                userWorkspaceName(user, normalizedWorkspaceId),
                resourceType,
                normalizedResourceId,
                trimToNull(resourceName),
                mode == WorkspaceAccessMode.SELECTED);
    }

    @Override
    @Transactional
    public void removeResource(
            String workspaceId, AgentCoreResourceType resourceType, String resourceId) {
        String normalizedWorkspaceId = requireText(workspaceId, "workspaceId");
        String normalizedResourceId = requireText(resourceId, "resourceId");
        if (isNameAddressed(resourceType)) {
            ownershipRepository.deleteByWorkspaceIdAndResourceTypeAndResourceName(
                    normalizedWorkspaceId, resourceType.value(), normalizedResourceId);
            userExtraResourceRepository.deleteByWorkspaceIdAndResourceKindAndResourceName(
                    normalizedWorkspaceId, resourceType.value(), normalizedResourceId);
            userGroupResourceRepository.deleteByWorkspaceIdAndResourceKindAndResourceName(
                    normalizedWorkspaceId, resourceType.value(), normalizedResourceId);
        }
        // 普通资源按 ID 删除；对名称定址的资源同时兼容旧数据。
        ownershipRepository.deleteByWorkspaceIdAndResourceTypeAndResourceId(
                normalizedWorkspaceId, resourceType.value(), normalizedResourceId);
        userExtraResourceRepository.deleteByWorkspaceIdAndResourceKindAndResourceId(
                normalizedWorkspaceId, resourceType.value(), normalizedResourceId);
        userGroupResourceRepository.deleteByWorkspaceIdAndResourceKindAndResourceId(
                normalizedWorkspaceId, resourceType.value(), normalizedResourceId);
    }

    private WorkspaceGrantResult buildUserWorkspaceResult(
            User user,
            String groupName,
            String workspaceId,
            UserExtraWorkspace direct,
            UserGroupWorkspace inherited) {
        WorkspaceAccessMode directMode = direct == null ? null : normalizeMode(direct.getAccessMode());
        WorkspaceAccessMode inheritedMode = inherited == null ? null : normalizeMode(inherited.getAccessMode());
        WorkspaceAccessMode effectiveMode = mergeModes(directMode, inheritedMode);
        List<InheritedAccessGrantView> inheritedViews = inherited == null
                ? List.of()
                : List.of(InheritedAccessGrantView.builder()
                        .userGroupId(user.getUserGroupId())
                        .userGroupName(groupName)
                        .accessMode(inheritedMode.name())
                        .build());
        return WorkspaceGrantResult.builder()
                .workspaceId(workspaceId)
                .workspaceName(firstText(
                        direct == null ? null : direct.getWorkspaceName(),
                        inherited == null ? null : inherited.getWorkspaceName(),
                        workspaceId))
                .direct(directMode == null
                        ? null
                        : AccessGrantView.builder().accessMode(directMode.name()).build())
                .inherited(inheritedViews)
                .effective(AccessGrantView.builder().accessMode(effectiveMode.name()).build())
                .build();
    }

    private WorkspaceGrantResult buildGroupWorkspaceResult(UserGroupWorkspace row) {
        String mode = normalizeMode(row.getAccessMode()).name();
        AccessGrantView view = AccessGrantView.builder().accessMode(mode).build();
        return WorkspaceGrantResult.builder()
                .workspaceId(row.getWorkspaceId())
                .workspaceName(firstText(row.getWorkspaceName(), row.getWorkspaceId()))
                .direct(view)
                .inherited(List.of())
                .effective(view)
                .build();
    }

    private List<WorkspaceInput> normalizeWorkspaces(UpdateWorkspaceGrantsParam param) {
        List<UpdateWorkspaceGrantsParam.WorkspaceItem> source =
                param == null || param.getWorkspaces() == null ? List.of() : param.getWorkspaces();
        Map<String, WorkspaceInput> unique = new LinkedHashMap<>();
        for (UpdateWorkspaceGrantsParam.WorkspaceItem item : source) {
            if (item == null) {
                throw new BusinessException(ErrorCode.INVALID_PARAMETER, "workspaces 不能包含 null");
            }
            String workspaceId = requireText(item.getWorkspaceId(), "workspaceId");
            WorkspaceAccessMode accessMode = WorkspaceAccessMode.parse(item.getAccessMode());
            if (unique.containsKey(workspaceId)) {
                throw new BusinessException(ErrorCode.INVALID_PARAMETER, "workspaceId 重复：" + workspaceId);
            }
            unique.put(
                    workspaceId,
                    new WorkspaceInput(
                            workspaceId, trimToNull(item.getWorkspaceName()), accessMode));
        }
        return new ArrayList<>(unique.values());
    }

    private Map<AgentCoreResourceType, Set<String>> normalizeResources(
            SelectedWorkspaceResources resources) {
        if (resources == null) {
            throw new BusinessException(ErrorCode.INVALID_PARAMETER, "selectedResources 不能为空");
        }
        Map<AgentCoreResourceType, Set<String>> result = new EnumMap<>(AgentCoreResourceType.class);
        putIds(result, AgentCoreResourceType.MANAGED_AGENT, resources.getManagedAgentIds());
        putIds(result, AgentCoreResourceType.CUSTOM_AGENT, resources.getCustomAgentIds());
        putIds(result, AgentCoreResourceType.EXTERNAL_AGENT, resources.getExternalAgentIds());
        putIds(result, AgentCoreResourceType.SERVICE_ENDPOINT, resources.getServiceEndpointIds());
        putIds(result, AgentCoreResourceType.MODEL_CONNECTION, resources.getModelConnectionIds());
        putIds(result, AgentCoreResourceType.MODEL, resources.getModelIds());
        putIds(result, AgentCoreResourceType.CREDENTIAL, resources.getCredentialIds());
        putIds(result, AgentCoreResourceType.MCP_SERVER, resources.getMcpServerIds());
        putIds(result, AgentCoreResourceType.KNOWLEDGE_BASE, resources.getKnowledgeBaseIds());
        putIds(result, AgentCoreResourceType.SKILL, resources.getSkillNames());
        putIds(result, AgentCoreResourceType.MEMORY_STORE, resources.getMemoryStoreNames());
        return result;
    }

    private static void putIds(
            Map<AgentCoreResourceType, Set<String>> target,
            AgentCoreResourceType type,
            List<String> source) {
        Set<String> ids = new LinkedHashSet<>();
        if (source != null) {
            for (String value : source) {
                ids.add(requireText(value, type.value() + " resourceId"));
            }
        }
        target.put(type, ids);
    }

    private List<ResolvedResource> resolveSubmittedResources(
            Map<AgentCoreResourceType, Set<String>> selected,
            List<SelectedResourceDetail> details,
            List<ResolvedResource> existing) {
        Map<String, ResolvedResource> existingByAccessKey = existing.stream()
                .collect(Collectors.toMap(
                        resource -> resourceKey(
                                resource.type,
                                resourceAccessKey(
                                        resource.type,
                                        resource.resourceId,
                                        resource.resourceName)),
                        Function.identity(),
                        (left, right) -> right,
                        LinkedHashMap::new));
        Map<String, ResolvedResource> submittedByAccessKey = new LinkedHashMap<>();
        for (SelectedResourceDetail detail : details == null ? List.<SelectedResourceDetail>of() : details) {
            if (detail == null) {
                throw new BusinessException(ErrorCode.INVALID_PARAMETER, "resourceDetails 不能包含 null");
            }
            AgentCoreResourceType type = AgentCoreResourceType.parse(detail.getResourceType());
            ResolvedResource resource = new ResolvedResource(
                    type,
                    requireText(detail.getResourceId(), type.value() + " resourceId"),
                    requireText(detail.getResourceName(), type.value() + " resourceName"));
            String accessKey = resourceAccessKey(type, resource.resourceId, resource.resourceName);
            if (!selected.getOrDefault(type, Set.of()).contains(accessKey)) {
                throw new BusinessException(
                        ErrorCode.INVALID_PARAMETER,
                        "resourceDetails 包含未选择的资源：" + type.value() + "/" + accessKey);
            }
            if (submittedByAccessKey.put(resourceKey(type, accessKey), resource) != null) {
                throw new BusinessException(
                        ErrorCode.INVALID_PARAMETER,
                        "resourceDetails 资源重复：" + type.value() + "/" + accessKey);
            }
        }

        List<ResolvedResource> resolved = new ArrayList<>();
        selected.forEach((type, accessKeys) -> accessKeys.forEach(accessKey -> {
            String key = resourceKey(type, accessKey);
            ResolvedResource resource = submittedByAccessKey.get(key);
            if (resource == null) {
                resource = existingByAccessKey.get(key);
            }
            if (resource == null) {
                throw new BusinessException(
                        ErrorCode.INVALID_PARAMETER,
                        "新增资源授权缺少 ID/名称元数据：" + type.value() + "/" + accessKey);
            }
            resolved.add(resource);
        }));
        return resolved;
    }

    private static List<ResolvedResource> resolvedResourcesFromUserRows(
            List<UserExtraResource> rows) {
        return rows.stream()
                .map(row -> new ResolvedResource(
                        AgentCoreResourceType.parse(row.getResourceKind()),
                        row.getResourceId(),
                        row.getResourceName()))
                .collect(Collectors.toList());
    }

    private static List<ResolvedResource> resolvedResourcesFromGroupRows(
            List<UserGroupResource> rows) {
        return rows.stream()
                .map(row -> new ResolvedResource(
                        AgentCoreResourceType.parse(row.getResourceKind()),
                        row.getResourceId(),
                        row.getResourceName()))
                .collect(Collectors.toList());
    }

    private static String resourceKey(AgentCoreResourceType type, String accessKey) {
        return type.value() + "\u0000" + accessKey;
    }

    private List<UserExtraResource> buildUserResourceRows(
            String userId,
            String workspaceId,
            String workspaceName,
            List<ResolvedResource> resources) {
        LocalDateTime now = LocalDateTime.now();
        return resources.stream()
                .map(resource -> UserExtraResource.builder()
                        .userId(userId)
                        .workspaceId(workspaceId)
                        .workspaceName(workspaceName)
                        .resourceKind(resource.type.value())
                        .resourceId(resource.resourceId)
                        .resourceName(resource.resourceName)
                        .createdAt(now)
                        .updatedAt(now)
                        .build())
                .collect(Collectors.toList());
    }

    private List<UserGroupResource> buildGroupResourceRows(
            String userGroupId,
            String workspaceId,
            String workspaceName,
            List<ResolvedResource> resources) {
        LocalDateTime now = LocalDateTime.now();
        return resources.stream()
                .map(resource -> UserGroupResource.builder()
                        .userGroupId(userGroupId)
                        .workspaceId(workspaceId)
                        .workspaceName(workspaceName)
                        .resourceKind(resource.type.value())
                        .resourceId(resource.resourceId)
                        .resourceName(resource.resourceName)
                        .createdAt(now)
                        .updatedAt(now)
                        .build())
                .collect(Collectors.toList());
    }

    private static SelectedWorkspaceResources resourcesFromUserRows(List<UserExtraResource> rows) {
        SelectedWorkspaceResources result = emptyResources();
        rows.forEach(row -> {
            AgentCoreResourceType type = AgentCoreResourceType.parse(row.getResourceKind());
            addResource(result, type, resourceAccessKey(type, row.getResourceId(), row.getResourceName()));
        });
        return result;
    }

    private static SelectedWorkspaceResources resourcesFromGroupRows(List<UserGroupResource> rows) {
        SelectedWorkspaceResources result = emptyResources();
        rows.forEach(row -> {
            AgentCoreResourceType type = AgentCoreResourceType.parse(row.getResourceKind());
            addResource(result, type, resourceAccessKey(type, row.getResourceId(), row.getResourceName()));
        });
        return result;
    }

    private static SelectedWorkspaceResources mergeResources(
            SelectedWorkspaceResources left, SelectedWorkspaceResources right) {
        SelectedWorkspaceResources result = emptyResources();
        forEachResource(left, (type, id) -> addResource(result, type, id));
        forEachResource(right, (type, id) -> addResource(result, type, id));
        return result;
    }

    private static void forEachResource(
            SelectedWorkspaceResources resources, ResourceConsumer consumer) {
        normalizeList(resources.getManagedAgentIds()).forEach(id -> consumer.accept(AgentCoreResourceType.MANAGED_AGENT, id));
        normalizeList(resources.getCustomAgentIds()).forEach(id -> consumer.accept(AgentCoreResourceType.CUSTOM_AGENT, id));
        normalizeList(resources.getExternalAgentIds()).forEach(id -> consumer.accept(AgentCoreResourceType.EXTERNAL_AGENT, id));
        normalizeList(resources.getServiceEndpointIds()).forEach(id -> consumer.accept(AgentCoreResourceType.SERVICE_ENDPOINT, id));
        normalizeList(resources.getModelConnectionIds()).forEach(id -> consumer.accept(AgentCoreResourceType.MODEL_CONNECTION, id));
        normalizeList(resources.getModelIds()).forEach(id -> consumer.accept(AgentCoreResourceType.MODEL, id));
        normalizeList(resources.getCredentialIds()).forEach(id -> consumer.accept(AgentCoreResourceType.CREDENTIAL, id));
        normalizeList(resources.getMcpServerIds()).forEach(id -> consumer.accept(AgentCoreResourceType.MCP_SERVER, id));
        normalizeList(resources.getKnowledgeBaseIds()).forEach(id -> consumer.accept(AgentCoreResourceType.KNOWLEDGE_BASE, id));
        normalizeList(resources.getSkillNames()).forEach(id -> consumer.accept(AgentCoreResourceType.SKILL, id));
        normalizeList(resources.getMemoryStoreNames()).forEach(id -> consumer.accept(AgentCoreResourceType.MEMORY_STORE, id));
    }

    private static void addResource(
            SelectedWorkspaceResources target, AgentCoreResourceType type, String id) {
        List<String> list;
        switch (type) {
            case MANAGED_AGENT:
                list = target.getManagedAgentIds();
                break;
            case CUSTOM_AGENT:
                list = target.getCustomAgentIds();
                break;
            case EXTERNAL_AGENT:
                list = target.getExternalAgentIds();
                break;
            case SERVICE_ENDPOINT:
                list = target.getServiceEndpointIds();
                break;
            case MODEL_CONNECTION:
                list = target.getModelConnectionIds();
                break;
            case MODEL:
                list = target.getModelIds();
                break;
            case CREDENTIAL:
                list = target.getCredentialIds();
                break;
            case MCP_SERVER:
                list = target.getMcpServerIds();
                break;
            case KNOWLEDGE_BASE:
                list = target.getKnowledgeBaseIds();
                break;
            case SKILL:
                list = target.getSkillNames();
                break;
            case MEMORY_STORE:
                list = target.getMemoryStoreNames();
                break;
            default:
                throw new IllegalStateException("Unsupported type " + type);
        }
        if (!list.contains(id)) {
            list.add(id);
        }
    }

    private static SelectedWorkspaceResources emptyResources() {
        return new SelectedWorkspaceResources();
    }

    private static List<String> normalizeList(List<String> values) {
        return values == null ? List.of() : values;
    }

    private Map<AgentCoreResourceType, Long> normalizeQuotaItems(
            UpdateUserWorkspaceQuotaParam param) {
        List<UpdateUserWorkspaceQuotaParam.ResourceQuotaItem> items =
                param == null || param.getItems() == null ? List.of() : param.getItems();
        Map<AgentCoreResourceType, Long> result = new EnumMap<>(AgentCoreResourceType.class);
        for (UpdateUserWorkspaceQuotaParam.ResourceQuotaItem item : items) {
            if (item == null) {
                throw new BusinessException(ErrorCode.INVALID_PARAMETER, "items 不能包含 null");
            }
            AgentCoreResourceType type = AgentCoreResourceType.parse(item.getResourceType());
            if (item.getLimit() < -1L) {
                throw new BusinessException(ErrorCode.INVALID_PARAMETER, "limit 只能为 -1 或非负整数");
            }
            if (result.put(type, item.getLimit()) != null) {
                throw new BusinessException(ErrorCode.INVALID_PARAMETER, "resourceType 重复：" + type.value());
            }
        }
        return result;
    }

    private Map<AgentCoreResourceType, Long> groupLimits(User user, String workspaceId) {
        if (!userGroupWorkspaceRepository.existsByUserGroupIdAndWorkspaceId(
                user.getUserGroupId(), workspaceId)) {
            return new EnumMap<>(AgentCoreResourceType.class);
        }
        return userGroupWorkspaceQuotaRepository
                .findByUserGroupIdAndWorkspaceIdOrderByResourceTypeAsc(
                        user.getUserGroupId(), workspaceId)
                .stream()
                .collect(Collectors.toMap(
                        row -> AgentCoreResourceType.parse(row.getResourceType()),
                        UserGroupWorkspaceQuota::getLimitValue,
                        (left, right) -> right,
                        () -> new EnumMap<>(AgentCoreResourceType.class)));
    }

    private Map<AgentCoreResourceType, Long> systemLimits() {
        return systemQuotaRepository.findAllByOrderByResourceTypeAsc().stream()
                .collect(Collectors.toMap(
                        row -> AgentCoreResourceType.parse(row.getResourceType()),
                        SystemResourceQuotaDefault::getLimitValue,
                        (left, right) -> right,
                        () -> new EnumMap<>(AgentCoreResourceType.class)));
    }

    private User requireUser(String userId) {
        String normalized = requireText(userId, "userId");
        return userRepository.findById(normalized)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "User", normalized));
    }

    private UserGroup requireUserGroup(String userGroupId) {
        String normalized = requireText(userGroupId, "userGroupId");
        return userGroupRepository.findById(normalized)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "UserGroup", normalized));
    }

    private UserGroupWorkspace requireGroupWorkspace(String userGroupId, String workspaceId) {
        return userGroupWorkspaceRepository
                .findFirstByUserGroupIdAndWorkspaceId(userGroupId, workspaceId)
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.INVALID_PARAMETER, "必须先向用户组授权 Workspace：" + workspaceId));
    }

    private String userWorkspaceName(User user, String workspaceId) {
        String directName = userExtraWorkspaceRepository
                .findFirstByUserIdAndWorkspaceId(user.getId(), workspaceId)
                .map(UserExtraWorkspace::getWorkspaceName)
                .orElse(null);
        String inheritedName = userGroupWorkspaceRepository
                .findFirstByUserGroupIdAndWorkspaceId(user.getUserGroupId(), workspaceId)
                .map(UserGroupWorkspace::getWorkspaceName)
                .orElse(null);
        return firstText(directName, inheritedName, workspaceId);
    }

    private WorkspaceAccessMode requireUserWorkspaceMode(User user, String workspaceId) {
        WorkspaceAccessMode mode = effectiveWorkspaceMode(user, workspaceId);
        if (mode == null) {
            throw new BusinessException(
                    ErrorCode.INVALID_PARAMETER, "必须先向用户授权 Workspace：" + workspaceId);
        }
        return mode;
    }

    /** Runtime authorization failure for developer APIs. Admin configuration APIs keep using 400
     * when their required Workspace grant has not been configured yet. */
    private WorkspaceAccessMode requireCurrentUserWorkspaceMode(User user, String workspaceId) {
        WorkspaceAccessMode mode = effectiveWorkspaceMode(user, workspaceId);
        if (mode == null) {
            throw new BusinessException(
                    ErrorCode.FORBIDDEN, "未获得 Workspace 权限：" + workspaceId);
        }
        return mode;
    }

    private WorkspaceAccessMode effectiveWorkspaceMode(User user, String workspaceId) {
        WorkspaceAccessMode direct = userExtraWorkspaceRepository
                .findFirstByUserIdAndWorkspaceId(user.getId(), workspaceId)
                .map(row -> normalizeMode(row.getAccessMode()))
                .orElse(null);
        WorkspaceAccessMode inherited = userGroupWorkspaceRepository
                .findFirstByUserGroupIdAndWorkspaceId(user.getUserGroupId(), workspaceId)
                .map(row -> normalizeMode(row.getAccessMode()))
                .orElse(null);
        return mergeModes(direct, inherited);
    }

    private static WorkspaceAccessMode mergeModes(
            WorkspaceAccessMode direct, WorkspaceAccessMode inherited) {
        if (direct == WorkspaceAccessMode.ALL || inherited == WorkspaceAccessMode.ALL) {
            return WorkspaceAccessMode.ALL;
        }
        if (direct == WorkspaceAccessMode.SELECTED || inherited == WorkspaceAccessMode.SELECTED) {
            return WorkspaceAccessMode.SELECTED;
        }
        return null;
    }

    private static WorkspaceAccessMode normalizeMode(String value) {
        return StringUtils.hasText(value)
                ? WorkspaceAccessMode.parse(value)
                : WorkspaceAccessMode.SELECTED;
    }

    private static boolean isNameAddressed(AgentCoreResourceType type) {
        return type == AgentCoreResourceType.SKILL || type == AgentCoreResourceType.MEMORY_STORE;
    }

    private static String resourceAccessKey(
            AgentCoreResourceType type, String resourceId, String resourceName) {
        if (isNameAddressed(type) && StringUtils.hasText(resourceName)) {
            return resourceName.trim();
        }
        return requireText(resourceId, type.value() + " resourceId");
    }

    private static String requireText(String value, String field) {
        if (!StringUtils.hasText(value)) {
            throw new BusinessException(ErrorCode.INVALID_PARAMETER, field + " 不能为空");
        }
        return value.trim();
    }

    private static String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private static String firstText(String... values) {
        for (String value : values) {
            if (StringUtils.hasText(value)) {
                return value.trim();
            }
        }
        return null;
    }

    private static final class WorkspaceInput {
        private final String workspaceId;
        private final String workspaceName;
        private final WorkspaceAccessMode accessMode;

        private WorkspaceInput(
                String workspaceId, String workspaceName, WorkspaceAccessMode accessMode) {
            this.workspaceId = workspaceId;
            this.workspaceName = workspaceName;
            this.accessMode = accessMode;
        }
    }

    private static final class ResolvedResource {
        private final AgentCoreResourceType type;
        private final String resourceId;
        private final String resourceName;

        private ResolvedResource(
                AgentCoreResourceType type, String resourceId, String resourceName) {
            this.type = type;
            this.resourceId = resourceId;
            this.resourceName = resourceName;
        }
    }

    @FunctionalInterface
    private interface ResourceConsumer {
        void accept(AgentCoreResourceType type, String id);
    }
}
