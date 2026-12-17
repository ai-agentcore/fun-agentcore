package com.funagent.repository;

import com.funagent.entity.UserWorkspaceQuota;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserWorkspaceQuotaRepository extends JpaRepository<UserWorkspaceQuota, String> {

    List<UserWorkspaceQuota> findByUserIdAndWorkspaceIdOrderByResourceTypeAsc(
            String userId, String workspaceId);

    Optional<UserWorkspaceQuota> findByUserIdAndWorkspaceIdAndResourceType(
            String userId, String workspaceId, String resourceType);

    void deleteByUserIdAndWorkspaceId(String userId, String workspaceId);

    void deleteByUserId(String userId);
}
