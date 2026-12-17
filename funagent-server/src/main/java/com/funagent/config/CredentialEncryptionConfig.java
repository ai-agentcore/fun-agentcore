package com.funagent.config;

import com.funagent.core.util.Aes256Util;
import com.funagent.entity.WebProperties;
import com.funagent.repository.WebPropertiesRepository;
import java.util.Base64;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;

@Slf4j
@Configuration
@RequiredArgsConstructor
public class CredentialEncryptionConfig {

    private static final int AES_KEY_LEN = 32;
    /** web_properties 中存储凭证加密密钥的 key */
    private static final String WEB_KEY_CREDENTIAL_ENCRYPTION = "APP_CREDENTIAL_ENCRYPTION_KEY";

    @Value("${app.credential-encryption-key:}")
    private String defaultBase64Key;

    private final WebPropertiesRepository webPropertiesRepository;

    @Bean
    public Aes256Util aes256Util() {
        String base64Key = null;
        try {
            base64Key = webPropertiesRepository.findById(WEB_KEY_CREDENTIAL_ENCRYPTION)
                    .map(WebProperties::getProV)
                    .filter(StringUtils::hasText)
                    .map(String::trim)
                    .orElse(null);
        } catch (Exception e) {
            log.debug("Read APP_CREDENTIAL_ENCRYPTION_KEY from web_properties failed, use default", e);
        }
        if (!StringUtils.hasText(base64Key)) {
            base64Key = defaultBase64Key;
        }
        byte[] keyBytes;
        if (StringUtils.hasText(base64Key)) {
            try {
                keyBytes = Base64.getDecoder().decode(base64Key.trim());
                if (keyBytes.length != AES_KEY_LEN) {
                    log.warn("Credential encryption key must decode to 32 bytes, got {}; using default", keyBytes.length);
                    keyBytes = resolveDefaultKeyBytes();
                }
            } catch (Exception e) {
                log.warn("Credential encryption key decode failed, using default", e);
                keyBytes = resolveDefaultKeyBytes();
            }
        } else {
            keyBytes = resolveDefaultKeyBytes();
        }
        return new Aes256Util(keyBytes);
    }

    private byte[] resolveDefaultKeyBytes() {
        if (StringUtils.hasText(defaultBase64Key)) {
            try {
                byte[] decoded = Base64.getDecoder().decode(defaultBase64Key.trim());
                if (decoded.length == AES_KEY_LEN) {
                    return decoded;
                }
            } catch (Exception ignored) {
                // fall through to random
            }
        }
        byte[] random = new byte[AES_KEY_LEN];
        new java.security.SecureRandom().nextBytes(random);
        log.warn("Using random credential encryption key (credentials will not decrypt after restart). Set web_properties.APP_CREDENTIAL_ENCRYPTION_KEY or app.credential-encryption-key.");
        return random;
    }
}
