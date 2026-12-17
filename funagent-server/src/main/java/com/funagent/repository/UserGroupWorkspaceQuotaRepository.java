package com.funagent.repository;

import com.funagent.entity.UserGroupWorkspaceQuota;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserGroupWorkspaceQuotaRepository
        extends JpaRepository<UserGroupWorkspaceQuota, String> {

    List<UserGroupWorkspaceQuota> findByUserGroupIdAndWorkspaceIdOrderByResourceTypeAsc(
            String userGroupId, String workspaceId);

    Optional<UserGroupWorkspaceQuota> findByUserGroupIdAndWorkspaceIdAndResourceType(
            String userGroupId, String workspaceId, String resourceType);

    void deleteByUserGroupIdAndWorkspaceId(String userGroupId, String workspaceId);

    void deleteByUserGroupId(String userGroupId);
}
