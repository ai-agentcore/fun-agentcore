package com.funagent.entity;

import java.time.LocalDateTime;
import javax.persistence.*;
import lombok.*;

@Entity
@Table(
        name = "administrator",
        uniqueConstraints = {
            @UniqueConstraint(columnNames = {"admin_id"}, name = "uk_admin_id"),
            @UniqueConstraint(columnNames = {"username"}, name = "uk_username")
        })
@Data
@EqualsAndHashCode(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Administrator extends BaseEntity {
    @Id
    @Column(length = 36)
    private String id;

    @PrePersist
    public void generateId() {
        if (id == null) {
            id = java.util.UUID.randomUUID().toString();
        }
    }

    @Column(name = "admin_id", nullable = false, unique = true, length = 64)
    private String adminId;

    @Column(nullable = false, unique = true, length = 64)
    private String username;

    @Column(name = "password_hash", nullable = false, length = 255)
    private String passwordHash;

    @Column(name = "last_login_time", columnDefinition = "datetime(3)")
    private LocalDateTime lastLoginTime;
}
