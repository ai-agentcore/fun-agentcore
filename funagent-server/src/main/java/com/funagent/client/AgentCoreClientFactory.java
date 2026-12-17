package com.funagent.client;

import com.aliyun.agentcore20260804.Client;
import com.aliyun.teaopenapi.models.Config;
import com.funagent.config.AgentCoreProperties;
import com.funagent.core.exception.BusinessException;
import com.funagent.core.exception.ErrorCode;
import com.funagent.dto.KeyCredentialDto;
import com.funagent.entity.WebProperties;
import com.funagent.repository.WebPropertiesRepository;
import com.funagent.service.KeyCredentialService;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/** Builds the AgentCore OpenAPI SDK client from FunAgent's encrypted credentials and region. */
@Slf4j
@Component
@RequiredArgsConstructor
public class AgentCoreClientFactory {

    private static final String REGION_ID_KEY = "regionId";
    private static final String DEFAULT_REGION = "cn-hangzhou";
    private static final String ENDPOINT_TEMPLATE = "agentcore.%s.aliyuncs.com";

    private final KeyCredentialService keyCredentialService;
    private final WebPropertiesRepository webPropertiesRepository;
    private final AgentCoreProperties agentCoreProperties;

    private volatile Client cachedClient;

    public Client getClient() {
        Client client = cachedClient;
        if (client != null) {
            return client;
        }
        synchronized (this) {
            if (cachedClient != null) {
                return cachedClient;
            }
            KeyCredentialDto credential = keyCredentialService.getDecrypted();
            if (credential == null
                    || !StringUtils.hasText(credential.getAccessKey())
                    || !StringUtils.hasText(credential.getAccessSecret())) {
                return null;
            }
            String regionId = resolveRegionId();
            String endpoint = StringUtils.hasText(agentCoreProperties.getEndpoint())
                    ? agentCoreProperties.getEndpoint().trim()
                    : String.format(ENDPOINT_TEMPLATE, regionId);
            try {
                Config config = new Config()
                        .setAccessKeyId(credential.getAccessKey())
                        .setAccessKeySecret(credential.getAccessSecret())
                        .setRegionId(regionId)
                        .setEndpoint(endpoint);
                if (StringUtils.hasText(credential.getStsToken())) {
                    config.setSecurityToken(credential.getStsToken());
                }
                cachedClient = new Client(config);
                log.info("Created AgentCore OpenAPI client endpoint={}, regionId={}", endpoint, regionId);
                return cachedClient;
            } catch (Exception e) {
                log.warn("Build AgentCore OpenAPI client failed endpoint={}, regionId={}", endpoint, regionId, e);
                return null;
            }
        }
    }

    public Client requireClient() {
        Client client = getClient();
        if (client == null) {
            throw new BusinessException(
                    ErrorCode.INTERNAL_ERROR,
                    "AgentCore client is unavailable; configure credentials via /api/system/settings/credentials");
        }
        return client;
    }

    public String resolveRegionId() {
        return Optional.ofNullable(webPropertiesRepository.findById(REGION_ID_KEY).orElse(null))
                .map(WebProperties::getProV)
                .filter(StringUtils::hasText)
                .orElse(DEFAULT_REGION);
    }

    public void clearCache() {
        cachedClient = null;
    }
}
