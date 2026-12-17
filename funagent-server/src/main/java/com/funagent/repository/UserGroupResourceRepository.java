package com.funagent.repository;

import com.funagent.entity.UserGroupResource;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserGroupResourceRepository extends JpaRepository<UserGroupResource, String> {

    List<UserGroupResource> findByUserGroupIdAndWorkspaceIdOrderByResourceKindAscResourceIdAsc(
            String userGroupId, String workspaceId);

    boolean existsByResourceKindAndResourceId(String resourceKind, String resourceId);

    boolean existsByUserGroupIdAndResourceKindAndResourceId(
            String userGroupId, String resourceKind, String resourceId);

    List<UserGroupResource> findByUserGroupIdAndResourceKind(String userGroupId, String resourceKind);

    List<UserGroupResource> findByUserGroupIdAndWorkspaceIdAndResourceKind(
            String userGroupId, String workspaceId, String resourceKind);

    boolean existsByUserGroupIdAndWorkspaceIdAndResourceKindAndResourceId(
            String userGroupId, String workspaceId, String resourceKind, String resourceId);

    boolean existsByUserGroupIdAndWorkspaceIdAndResourceKindAndResourceName(
            String userGroupId, String workspaceId, String resourceKind, String resourceName);

    long countByUserGroupId(String userGroupId);

    long countByUserGroupIdAndResourceKind(String userGroupId, String resourceKind);

    void deleteByUserGroupIdAndResourceKind(String userGroupId, String resourceKind);

    void deleteByUserGroupIdAndWorkspaceIdAndResourceKind(
            String userGroupId, String workspaceId, String resourceKind);

    void deleteByUserGroupIdAndWorkspaceId(String userGroupId, String workspaceId);

    void deleteByWorkspaceIdAndResourceKindAndResourceId(
            String workspaceId, String resourceKind, String resourceId);

    void deleteByWorkspaceIdAndResourceKindAndResourceName(
            String workspaceId, String resourceKind, String resourceName);

    void deleteByUserGroupId(String userGroupId);
}
