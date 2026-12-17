package com.funagent.service.impl;

import com.funagent.entity.AgentCoreResourceOwnership;
import com.funagent.entity.UserExtraResource;
import com.funagent.repository.AgentCoreResourceOwnershipRepository;
import com.funagent.repository.UserExtraResourceRepository;
import com.funagent.support.enums.AgentCoreResourceType;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/** Persists the local bookkeeping that follows a successful AgentCore create call. */
@Service
@RequiredArgsConstructor
public class AgentCoreResourceRegistrationService {

    private final AgentCoreResourceOwnershipRepository ownershipRepository;
    private final UserExtraResourceRepository userExtraResourceRepository;

    @Transactional
    public void recordCreatedResource(
            String userId,
            String workspaceId,
            String workspaceName,
            AgentCoreResourceType resourceType,
            String resourceId,
            String resourceName,
            boolean createDirectGrant) {
        LocalDateTime now = LocalDateTime.now();
        if (ownershipRepository
                .findByWorkspaceIdAndResourceTypeAndResourceId(
                        workspaceId, resourceType.value(), resourceId)
                .isEmpty()) {
            ownershipRepository.save(AgentCoreResourceOwnership.builder()
                    .userId(userId)
                    .workspaceId(workspaceId)
                    .resourceType(resourceType.value())
                    .resourceId(resourceId)
                    .resourceName(trimToNull(resourceName))
                    .createdAt(now)
                    .updatedAt(now)
                    .build());
        }
        if (createDirectGrant
                && !userExtraResourceRepository
                        .existsByUserIdAndWorkspaceIdAndResourceKindAndResourceId(
                                userId, workspaceId, resourceType.value(), resourceId)) {
            userExtraResourceRepository.save(UserExtraResource.builder()
                    .userId(userId)
                    .workspaceId(workspaceId)
                    .workspaceName(workspaceName)
                    .resourceKind(resourceType.value())
                    .resourceId(resourceId)
                    .resourceName(trimToNull(resourceName))
                    .createdAt(now)
                    .updatedAt(now)
                    .build());
        }
    }

    private static String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
