package com.funagent.entity;

import javax.persistence.*;
import lombok.*;

@Entity
@Table(name = "key_credential")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class KeyCredential extends BaseEntity {

    @Id
    @Column(length = 36)
    private String id;

    @PrePersist
    public void generateId() {
        if (id == null) {
            id = java.util.UUID.randomUUID().toString();
        }
    }

    @Column(name = "access_key", length = 256)
    private String accessKey;

    @Column(name = "secret_key", length = 512)
    private String secretKey;

    @Column(name = "sts_token", length = 1024)
    private String stsToken;
}
