package com.funagent.entity;

import java.time.LocalDateTime;
import java.util.UUID;
import javax.persistence.*;
import lombok.*;

@Entity
@Table(
        name = "admin_api_key",
        uniqueConstraints = {
            @UniqueConstraint(columnNames = {"api_key"}, name = "uk_api_key")
        },
        indexes = {
            @Index(columnList = "admin_id", name = "idx_admin_id")
        })
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(of = "id", callSuper = false)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminApiKey extends BaseEntity {

    @Id
    @Column(length = 36)
    @Builder.Default
    private String id = UUID.randomUUID().toString();

    @PrePersist
    public void generateId() {
        if (id == null) {
            id = UUID.randomUUID().toString();
        }
    }

    @Column(name = "admin_id", nullable = false, length = 36)
    private String adminId;

    @Column(name = "name", nullable = false, length = 128)
    private String name;

    @Column(name = "api_key", nullable = false, unique = true, length = 64)
    private String apiKey;

    @Column(name = "key_prefix", nullable = false, length = 16)
    private String prefix;

    @Column(name = "status", nullable = false)
    private Integer status;

    @Column(name = "last_used_at", columnDefinition = "datetime(3)")
    private LocalDateTime lastUsedAt;

    @Column(name = "expires_at", columnDefinition = "datetime(3)")
    private LocalDateTime expiresAt;
}
