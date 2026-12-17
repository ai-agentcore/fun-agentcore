package com.funagent.entity;

import javax.persistence.*;
import lombok.*;

@Entity
@Table(name = "user_group_workspace")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserGroupWorkspace {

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

    @Column(name = "workspace_id", nullable = false, length = 128)
    private String workspaceId;

    @Column(name = "workspace_name", length = 256)
    private String workspaceName;

    @Builder.Default
    @Column(name = "access_mode", nullable = false, length = 16)
    private String accessMode = "SELECTED";

    @Column(name = "created_at")
    private java.time.LocalDateTime createdAt;

    @Column(name = "updated_at")
    private java.time.LocalDateTime updatedAt;
}
