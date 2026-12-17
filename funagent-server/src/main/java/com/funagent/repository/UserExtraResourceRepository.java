package com.funagent.repository;

import com.funagent.entity.UserExtraResource;
import java.util.Collection;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserExtraResourceRepository extends JpaRepository<UserExtraResource, String> {

    List<UserExtraResource> findByUserIdAndWorkspaceIdOrderByResourceKindAscResourceIdAsc(
            String userId, String workspaceId);

    List<UserExtraResource> findByUserIdOrderByIdAsc(String userId);

    List<UserExtraResource> findByUserIdIn(Collection<String> userIds);

    List<UserExtraResource> findByUserIdAndResourceKindOrderByIdAsc(String userId, String resourceKind);

    List<UserExtraResource> findByUserIdAndWorkspaceIdAndResourceKindOrderByIdAsc(
            String userId, String workspaceId, String resourceKind);

    boolean existsByUserIdAndWorkspaceIdAndResourceKindAndResourceId(
            String userId, String workspaceId, String resourceKind, String resourceId);

    boolean existsByUserIdAndWorkspaceIdAndResourceKindAndResourceName(
            String userId, String workspaceId, String resourceKind, String resourceName);

    Page<UserExtraResource> findByUserIdAndResourceKindOrderByIdAsc(String userId, String resourceKind, Pageable pageable);

    /** 批量查询多个用户绑定的某类资源（按 user_id、id 排序） */
    List<UserExtraResource> findByUserIdInAndResourceKindOrderByUserIdAscIdAsc(Collection<String> userIds, String resourceKind);

    void deleteByUserId(String userId);

    void deleteByUserIdAndResourceKind(String userId, String resourceKind);

    void deleteByUserIdAndResourceKindAndResourceId(String userId, String resourceKind, String resourceId);

    void deleteByUserIdAndWorkspaceIdAndResourceKind(
            String userId, String workspaceId, String resourceKind);

    void deleteByUserIdAndWorkspaceId(String userId, String workspaceId);

    void deleteByWorkspaceIdAndResourceKindAndResourceId(
            String workspaceId, String resourceKind, String resourceId);

    void deleteByWorkspaceIdAndResourceKindAndResourceName(
            String workspaceId, String resourceKind, String resourceName);
}
