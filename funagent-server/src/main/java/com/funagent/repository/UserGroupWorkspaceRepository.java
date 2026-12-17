package com.funagent.repository;

import com.funagent.entity.UserGroupWorkspace;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserGroupWorkspaceRepository extends JpaRepository<UserGroupWorkspace, String> {

    List<UserGroupWorkspace> findByUserGroupId(String userGroupId);

    List<UserGroupWorkspace> findByUserGroupIdIn(Collection<String> userGroupIds);

    Optional<UserGroupWorkspace> findFirstByUserGroupIdAndWorkspaceId(
            String userGroupId, String workspaceId);

    boolean existsByUserGroupIdAndWorkspaceId(String userGroupId, String workspaceId);

    @Modifying
    @Query("DELETE FROM UserGroupWorkspace u WHERE u.userGroupId = :userGroupId")
    void deleteByUserGroupId(@Param("userGroupId") String userGroupId);
}
