package com.funagent.entity;

import javax.persistence.*;
import lombok.*;

@Entity
@Table(name = "web_properties")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WebProperties {

    @Id
    @Column(name = "pro_k", length = 256)
    private String proK;

    @Column(name = "pro_v", columnDefinition = "text")
    private String proV;

    @Column(name = "created_at")
    private java.time.LocalDateTime createdAt;

    @Column(name = "updated_at")
    private java.time.LocalDateTime updatedAt;
}
