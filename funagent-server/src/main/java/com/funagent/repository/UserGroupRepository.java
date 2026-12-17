package com.funagent.repository;

import com.funagent.entity.UserGroup;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface UserGroupRepository extends BaseRepository<UserGroup, String> {

    Optional<UserGroup> findFirstByIsDefaultTrue();

    /** 按名称精确匹配，用于 SSO 根据 IdP 返回的 group 名解析为本系统用户组 */
    Optional<UserGroup> findByName(String name);

    List<UserGroup> findByNameIn(Collection<String> names);

    Page<UserGroup> findByNameContaining(String name, Pageable pageable);

    Page<UserGroup> findByDescriptionContaining(String description, Pageable pageable);

    Page<UserGroup> findByNameContainingAndDescriptionContaining(
            String name, String description, Pageable pageable);

    Page<UserGroup> findAllBy(Pageable pageable);

    @Modifying(clearAutomatically = true)
    @Query("UPDATE UserGroup u SET u.isDefault = false WHERE u.isDefault = true")
    int clearAllDefaultUserGroupFlags();
}
