package com.funagent.repository;

import com.funagent.entity.UserExtraWorkspace;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserExtraWorkspaceRepository extends JpaRepository<UserExtraWorkspace, String> {

    List<UserExtraWorkspace> findByUserIdOrderByIdAsc(String userId);

    Optional<UserExtraWorkspace> findFirstByUserIdAndWorkspaceId(String userId, String workspaceId);

    boolean existsByUserIdAndWorkspaceId(String userId, String workspaceId);

    /** 批量查询多个用户直接绑定的工作空间（按 userId、id 排序，用于取每用户第一个） */
    List<UserExtraWorkspace> findByUserIdInOrderByUserIdAscIdAsc(Collection<String> userIds);

    void deleteByUserId(String userId);

    void deleteByUserIdAndWorkspaceId(String userId, String workspaceId);
}
