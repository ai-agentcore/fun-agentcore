package com.funagent.service.impl;

import com.funagent.core.constant.Resources;
import com.funagent.core.exception.BusinessException;
import com.funagent.core.exception.ErrorCode;
import com.funagent.dto.params.agentcore.access.UpdateResourceGrantsParam;
import com.funagent.dto.params.agentcore.access.UpdateWorkspaceGrantsParam;
import com.funagent.dto.params.usergroup.CreateUserGroupParam;
import com.funagent.dto.params.usergroup.QueryUserGroupParam;
import com.funagent.dto.params.usergroup.UpdateUserGroupBasicParam;
import com.funagent.dto.result.common.PageResult;
import com.funagent.dto.result.usergroup.UserGroupListItemResult;
import com.funagent.dto.result.usergroup.UserGroupResult;
import com.funagent.entity.UserGroup;
import com.funagent.repository.UserGroupRepository;
import com.funagent.repository.UserGroupResourceRepository;
import com.funagent.repository.UserGroupWorkspaceQuotaRepository;
import com.funagent.repository.UserGroupWorkspaceRepository;
import com.funagent.repository.UserRepository;
import com.funagent.service.AgentCoreAccessControlService;
import com.funagent.service.UserGroupService;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
@Transactional
public class UserGroupServiceImpl implements UserGroupService {

    private static final Sort LIST_SORT =
            Sort.by(Sort.Order.desc("isDefault"), Sort.Order.desc("createAt"));

    private final UserGroupRepository userGroupRepository;
    private final UserRepository userRepository;
    private final UserGroupWorkspaceRepository workspaceRepository;
    private final UserGroupResourceRepository resourceRepository;
    private final UserGroupWorkspaceQuotaRepository quotaRepository;
    private final AgentCoreAccessControlService accessControlService;

    @Override
    public UserGroupResult createUserGroup(CreateUserGroupParam param) {
        if (userGroupRepository.findByName(param.getName().trim()).isPresent()) {
            throw new BusinessException(ErrorCode.CONFLICT, "用户组名称已存在");
        }
        UserGroup saved = userGroupRepository.save(UserGroup.builder()
                .name(param.getName().trim())
                .description(trimToNull(param.getDescription()))
                .isDefault(userGroupRepository.count() == 0)
                .build());
        initializeAccess(saved.getId(), param);
        return toResult(saved);
    }

    private void initializeAccess(String groupId, CreateUserGroupParam param) {
        if (param.getWorkspaces() != null) {
            UpdateWorkspaceGrantsParam workspaceParam = new UpdateWorkspaceGrantsParam();
            workspaceParam.setWorkspaces(param.getWorkspaces());
            accessControlService.replaceUserGroupWorkspaces(groupId, workspaceParam);
        }
        validateUniqueWorkspaceIds(
                param.getResources() == null
                        ? Collections.emptyList()
                        : param.getResources().stream()
                                .map(UpdateResourceGrantsParam::getWorkspaceId)
                                .collect(Collectors.toList()),
                "resources");
        if (param.getResources() != null) {
            param.getResources().forEach(item -> accessControlService.replaceUserGroupResources(groupId, item));
        }
        validateUniqueWorkspaceIds(
                param.getQuotas() == null
                        ? Collections.emptyList()
                        : param.getQuotas().stream().map(item -> item.getWorkspaceId()).collect(Collectors.toList()),
                "quotas");
        if (param.getQuotas() != null) {
            param.getQuotas().forEach(item -> accessControlService.replaceUserGroupWorkspaceQuota(
                    groupId, item.getWorkspaceId(), item.toUpdateParam()));
        }
    }

    private static void validateUniqueWorkspaceIds(List<String> workspaceIds, String field) {
        Set<String> seen = new LinkedHashSet<>();
        for (String workspaceId : workspaceIds) {
            if (!StringUtils.hasText(workspaceId)) {
                throw new BusinessException(ErrorCode.INVALID_PARAMETER, field + ".workspaceId 不能为空");
            }
            String normalized = workspaceId.trim();
            if (!seen.add(normalized)) {
                throw new BusinessException(
                        ErrorCode.INVALID_PARAMETER, field + " 中 workspaceId 重复：" + normalized);
            }
        }
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<UserGroupListItemResult> listUserGroups(
            QueryUserGroupParam param, Pageable pageable) {
        QueryUserGroupParam query = param == null ? new QueryUserGroupParam() : param;
        Pageable sorted = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), LIST_SORT);
        boolean hasName = StringUtils.hasText(query.getName());
        boolean hasDescription = StringUtils.hasText(query.getDescription());
        Page<UserGroup> page;
        if (hasName && hasDescription) {
            page = userGroupRepository.findByNameContainingAndDescriptionContaining(
                    query.getName().trim(), query.getDescription().trim(), sorted);
        } else if (hasName) {
            page = userGroupRepository.findByNameContaining(query.getName().trim(), sorted);
        } else if (hasDescription) {
            page = userGroupRepository.findByDescriptionContaining(query.getDescription().trim(), sorted);
        } else {
            page = userGroupRepository.findAllBy(sorted);
        }
        return new PageResult<UserGroupListItemResult>().convertFrom(page, this::toListItem);
    }

    @Override
    @Transactional(readOnly = true)
    public UserGroupResult getUserGroup(String id) {
        return toResult(requireGroup(id));
    }

    @Override
    @Transactional(readOnly = true)
    public UserGroupResult getUserGroupByName(String name) {
        if (!StringUtils.hasText(name)) {
            throw new BusinessException(ErrorCode.INVALID_PARAMETER, "name 不能为空");
        }
        return toResult(userGroupRepository.findByName(name.trim())
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, Resources.USER_GROUP, name.trim())));
    }

    @Override
    public UserGroupResult updateUserGroupBasic(String id, UpdateUserGroupBasicParam param) {
        UserGroup group = requireGroup(id);
        if (param == null) {
            return toResult(group);
        }
        if (param.getName() != null) {
            String name = param.getName().trim();
            if (!StringUtils.hasText(name)) {
                throw new BusinessException(ErrorCode.INVALID_PARAMETER, "用户组名称不能为空");
            }
            userGroupRepository.findByName(name)
                    .filter(existing -> !existing.getId().equals(id))
                    .ifPresent(existing -> {
                        throw new BusinessException(ErrorCode.CONFLICT, "用户组名称已存在");
                    });
            group.setName(name);
        }
        if (param.getDescription() != null) {
            group.setDescription(trimToNull(param.getDescription()));
        }
        if (Boolean.TRUE.equals(param.getIsDefault())) {
            userGroupRepository.clearAllDefaultUserGroupFlags();
            group.setIsDefault(true);
        }
        return toResult(userGroupRepository.save(group));
    }

    @Override
    public void deleteUserGroup(String id) {
        UserGroup group = requireGroup(id);
        if (Boolean.TRUE.equals(group.getIsDefault())) {
            throw new BusinessException(ErrorCode.CONFLICT, "默认用户组不能删除");
        }
        if (userRepository.countByUserGroupId(id) > 0) {
            throw new BusinessException(ErrorCode.CONFLICT, "用户组下仍有用户，不能删除");
        }
        quotaRepository.deleteByUserGroupId(id);
        resourceRepository.deleteByUserGroupId(id);
        workspaceRepository.deleteByUserGroupId(id);
        userGroupRepository.delete(group);
    }

    private UserGroup requireGroup(String id) {
        return userGroupRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, Resources.USER_GROUP, id));
    }

    private UserGroupResult toResult(UserGroup group) {
        UserGroupResult result = new UserGroupResult();
        result.setId(group.getId());
        result.setName(group.getName());
        result.setDescription(group.getDescription());
        result.setIsDefault(group.getIsDefault());
        result.setCreateAt(group.getCreateAt());
        result.setUpdatedAt(group.getUpdatedAt());
        return result;
    }

    private UserGroupListItemResult toListItem(UserGroup group) {
        return UserGroupListItemResult.builder()
                .id(group.getId())
                .name(group.getName())
                .description(group.getDescription())
                .userCount(userRepository.countByUserGroupId(group.getId()))
                .isDefault(group.getIsDefault())
                .createdAt(group.getCreateAt())
                .build();
    }

    private static String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
