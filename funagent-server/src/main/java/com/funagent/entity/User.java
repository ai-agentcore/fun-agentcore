package com.funagent.entity;

import java.time.LocalDateTime;
import javax.persistence.*;
import lombok.*;

@Entity
@Table(name = "user")
@Data
@EqualsAndHashCode(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class User extends BaseEntity {

    @Id
    @Column(length = 36)
    private String id;

    @PrePersist
    public void generateId() {
        if (id == null) {
            id = java.util.UUID.randomUUID().toString();
        }
    }

    @Column(nullable = false, length = 128, unique = true)
    private String username;

    @Column(nullable = false, length = 256, unique = true)
    private String email;

    @Column(name = "display_name", length = 128)
    private String displayName;

    @Column(name = "password_hash", length = 255)
    private String passwordHash;

    @Column(name = "avatar_url", length = 512)
    private String avatarUrl;

    @Column(name = "sso_id", length = 256)
    private String ssoId;

    @Column(name = "user_group_id", nullable = false, length = 36)
    private String userGroupId;

    /** 1=启用 0=禁用 */
    @Column(nullable = false)
    @Builder.Default
    private Integer status = 1;

    @Column(name = "last_login_at", columnDefinition = "datetime(3)")
    private LocalDateTime lastLoginAt;
}
