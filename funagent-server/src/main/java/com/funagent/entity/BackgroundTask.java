package com.funagent.entity;

import java.time.LocalDateTime;
import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "background_task")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BackgroundTask {

    @Id
    @Column(name = "id", length = 64, nullable = false)
    private String id;

    @Column(name = "task_type", length = 64, nullable = false)
    private String taskType;

    @Column(name = "status", length = 32, nullable = false)
    private String status;

    @Column(name = "phase", length = 128)
    private String phase;

    @Column(name = "progress", nullable = false)
    private Integer progress;

    @Column(name = "message", length = 2000)
    private String message;

    @Column(name = "payload_text", columnDefinition = "LONGTEXT")
    private String payloadText;

    @Column(name = "result_json", columnDefinition = "LONGTEXT")
    private String resultJson;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
}
