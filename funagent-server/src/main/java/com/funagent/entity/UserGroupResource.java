package com.funagent.entity;

import javax.persistence.*;
import lombok.*;

@Entity
@Table(name = "user_group_resource")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserGroupResource {

    @Id
    @Column(length = 36)
    private String id;

    @PrePersist
    public void generateId() {
        if (id == null) {
            id = java.util.UUID.randomUUID().toString();
        }
    }

    @Column(name = "user_group_id", nullable = false, length = 36)
    private String userGroupId;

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
    private java.time.LocalDateTime createdAt;

    @Column(name = "updated_at")
    private java.time.LocalDateTime updatedAt;
}
