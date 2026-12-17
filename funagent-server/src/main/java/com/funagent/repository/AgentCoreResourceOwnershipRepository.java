package com.funagent.repository;

import com.funagent.entity.AgentCoreResourceOwnership;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AgentCoreResourceOwnershipRepository
        extends JpaRepository<AgentCoreResourceOwnership, String> {

    long countByUserIdAndWorkspaceIdAndResourceType(
            String userId, String workspaceId, String resourceType);

    List<AgentCoreResourceOwnership> findByUserIdAndWorkspaceIdAndResourceType(
            String userId, String workspaceId, String resourceType);

    Optional<AgentCoreResourceOwnership> findByWorkspaceIdAndResourceTypeAndResourceId(
            String workspaceId, String resourceType, String resourceId);

    boolean existsByUserIdAndWorkspaceIdAndResourceTypeAndResourceId(
            String userId, String workspaceId, String resourceType, String resourceId);

    void deleteByWorkspaceIdAndResourceTypeAndResourceId(
            String workspaceId, String resourceType, String resourceId);

    void deleteByWorkspaceIdAndResourceTypeAndResourceName(
            String workspaceId, String resourceType, String resourceName);

    void deleteByUserId(String userId);
}
