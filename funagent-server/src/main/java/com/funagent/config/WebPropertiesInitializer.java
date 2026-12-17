package com.funagent.config;

import com.funagent.entity.WebProperties;
import com.funagent.repository.WebPropertiesRepository;
import java.util.Base64;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/**
 * 启动时初始化 web_properties：若不存在 APP_CREDENTIAL_ENCRYPTION_KEY 则插入默认值。
 */
@Slf4j
@Component
@Order(1)
@RequiredArgsConstructor
public class WebPropertiesInitializer implements ApplicationRunner {

    private static final String APP_CREDENTIAL_ENCRYPTION_KEY = "APP_CREDENTIAL_ENCRYPTION_KEY";
    private static final int AES_KEY_LEN = 32;

    @Value("${app.credential-encryption-key:}")
    private String defaultCredentialEncryptionKey;

    private final WebPropertiesRepository webPropertiesRepository;

    @Override
    public void run(ApplicationArguments args) {
        try {
            Optional<WebProperties> existing = webPropertiesRepository.findById(APP_CREDENTIAL_ENCRYPTION_KEY);
            if (existing.isPresent() && StringUtils.hasText(existing.get().getProV())) {
                log.debug("web_properties.{} already exists, skip init", APP_CREDENTIAL_ENCRYPTION_KEY);
                return;
            }
            String valueToSave = StringUtils.hasText(defaultCredentialEncryptionKey)
                    ? defaultCredentialEncryptionKey.trim()
                    : generateBase64Key();
            WebProperties entity = WebProperties.builder()
                    .proK(APP_CREDENTIAL_ENCRYPTION_KEY)
                    .proV(valueToSave)
                    .createdAt(java.time.LocalDateTime.now())
                    .updatedAt(java.time.LocalDateTime.now())
                    .build();
            webPropertiesRepository.save(entity);
            log.info("Initialized web_properties.{}", APP_CREDENTIAL_ENCRYPTION_KEY);
        } catch (Exception e) {
            log.warn("Init web_properties.{} failed", APP_CREDENTIAL_ENCRYPTION_KEY, e);
        }
    }

    private static String generateBase64Key() {
        byte[] key = new byte[AES_KEY_LEN];
        new java.security.SecureRandom().nextBytes(key);
        return Base64.getEncoder().encodeToString(key);
    }
}
