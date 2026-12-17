package com.funagent.repository;

import com.funagent.entity.User;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserRepository extends BaseRepository<User, String> {

    Optional<User> findByUsername(String username);

    Optional<User> findByEmail(String email);

    Optional<User> findBySsoId(String ssoId);

    boolean existsByUsername(String username);

    boolean existsByEmail(String email);

    Page<User> findAllBy(Pageable pageable);

    Page<User> findByUsernameContaining(String username, Pageable pageable);

    Page<User> findByEmailContaining(String email, Pageable pageable);

    Page<User> findByUsernameContainingAndEmailContaining(String username, String email, Pageable pageable);

    long countByStatus(Integer status);

    List<User> findByUserGroupId(String userGroupId);

    /** 隶属于该用户组的用户数量（{@code user.user_group_id} = 参数） */
    long countByUserGroupId(String userGroupId);

    @Query("SELECT u FROM User u WHERE LOWER(u.email) IN :emails")
    List<User> findByEmailLowerIn(@Param("emails") Collection<String> emails);

    @Query("SELECT u FROM User u WHERE LOWER(u.username) IN :usernames")
    List<User> findByUsernameLowerIn(@Param("usernames") Collection<String> usernames);
}
