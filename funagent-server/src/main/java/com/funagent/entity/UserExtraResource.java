package com.funagent.entity;

import java.time.LocalDateTime;
import javax.persistence.*;
import lombok.*;

@Entity
@Table(name = "user_extra_resource")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserExtraResource {

    @Id
    @Column(length = 36)
    private String id;

    @PrePersist
    public void generateId() {
        if (id == null) {
            id = java.util.UUID.randomUUID().toString();
        }
    }

    @Column(name = "user_id", nullable = false, length = 36)
    private String userId;

    @Column(name = "resource_kind", nullable = false, length = 32)
    private String resourceKind;

    @Column(name = "resource_id", nullable = false, length = 128)
    private String resourceId;

    @Column(name = "workspace_id", nullable = false, length = 128)
    private String workspaceId;

    @Column(name = "resource_name", length = 256)
    private String resourceName;

    @Column(name = "workspace_name", length = 256)
    private String workspaceName;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
