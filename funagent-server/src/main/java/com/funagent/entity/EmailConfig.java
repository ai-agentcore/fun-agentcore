package com.funagent.entity;

import javax.persistence.*;
import lombok.*;

@Entity
@Table(name = "email_config")
@Data
@EqualsAndHashCode(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EmailConfig extends BaseEntity {

    @Id
    @Column(length = 36)
    private String id;

    @PrePersist
    public void generateId() {
        if (id == null) {
            id = java.util.UUID.randomUUID().toString();
        }
    }

    @Column(name = "smtp_host", length = 256)
    private String smtpHost;

    @Column(name = "smtp_port")
    private Integer smtpPort;

    @Column(name = "sender_email", length = 256)
    private String senderEmail;

    @Column(name = "sender_name", length = 128)
    private String senderName;

    @Column(name = "email_account", length = 256)
    private String emailAccount;

    @Column(name = "auth_password", length = 512)
    private String authPassword;

    @Column(length = 32)
    private String encryption;
}
