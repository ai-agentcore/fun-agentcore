package com.funagent.entity;

import javax.persistence.*;
import lombok.*;

@Entity
@Table(name = "auth_config")
@Data
@EqualsAndHashCode(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuthConfig extends BaseEntity {

    @Id
    @Column(length = 36)
    private String id;

    @PrePersist
    public void generateId() {
        if (id == null) {
            id = java.util.UUID.randomUUID().toString();
        }
    }

    @Column(name = "allow_user_registration", nullable = false)
    private Boolean allowUserRegistration;

    @Column(name = "use_sso", nullable = false)
    private Boolean useSso;

    @Column(name = "sso_protocol_type", length = 32)
    private String ssoProtocolType;

    @Column(name = "idp_url", length = 512)
    private String idpUrl;

    @Column(name = "entity_id", length = 256)
    private String entityId;

    @Column(name = "client_id", length = 256)
    private String clientId;

    @Column(name = "x509_certificate", columnDefinition = "text")
    private String x509Certificate;

    @Column(name = "acs_url", length = 512)
    private String acsUrl;

    @Column(name = "slo_url", length = 512)
    private String sloUrl;

    @Column(name = "client_secret", length = 512)
    private String clientSecret;

    @Column(name = "corp_id", length = 256)
    private String corpId;

    @Column(name = "authorization_uri", length = 512)
    private String authorizationUri;

    @Column(name = "token_uri", length = 512)
    private String tokenUri;

    @Column(name = "scope", length = 256)
    private String scope;

    @Column(name = "issuer_uri", length = 512)
    private String issuerUri;

    @Column(name = "redirect_uri", length = 512)
    private String redirectUri;
}
