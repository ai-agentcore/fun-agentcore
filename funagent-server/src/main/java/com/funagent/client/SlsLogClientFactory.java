package com.funagent.client;

import com.aliyun.openservices.log.Client;
import com.funagent.dto.KeyCredentialDto;
import com.funagent.entity.WebProperties;
import com.funagent.repository.WebPropertiesRepository;
import com.funagent.service.KeyCredentialService;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import javax.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/**
 * 从 key_credential（解密）与 web_properties（regionId）构建 SLS 客户端。
 * AK/SK 和可选 STS Token 均通过 KeyCredentialService 获取。
 * 凭证通过 /system/settings/credentials 更新后需调用 {@link #clearCache()}。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SlsLogClientFactory {

    private static final String REGION_ID_KEY = "regionId";
    private static final String DEFAULT_REGION = "cn-hangzhou";
    private static final String SLS_ENDPOINT_TEMPLATE = "https://%s.log.aliyuncs.com";

    private final KeyCredentialService keyCredentialService;
    private final WebPropertiesRepository webPropertiesRepository;

    private final ConcurrentHashMap<String, Client> clientCache = new ConcurrentHashMap<>();

    /**
     * 获取指定地域的 SLS Client；有缓存则返回缓存，否则从 key_credential 读取凭证并创建。
     * 无凭证或解密失败时返回 null。
     *
     * @param regionId 地域，如 cn-hangzhou；为空时使用 web_properties 中的 regionId 或 cn-hangzhou
     */
    public synchronized Client getClient(String regionId) {
        String effectiveRegion = StringUtils.hasText(regionId) ? regionId.trim() : resolveRegionId();
        Client cached = clientCache.get(effectiveRegion);
        if (cached != null) {
            return cached;
        }
        synchronized (this) {
            cached = clientCache.get(effectiveRegion);
            if (cached != null) {
                return cached;
            }
            KeyCredentialDto dto = keyCredentialService.getDecrypted();
            if (dto == null || !StringUtils.hasText(dto.getAccessKey()) || !StringUtils.hasText(dto.getAccessSecret())) {
                return null;
            }
            try {
                String host = String.format(SLS_ENDPOINT_TEMPLATE, effectiveRegion);
                Client client = StringUtils.hasText(dto.getStsToken())
                        ? new Client(host, dto.getAccessKey(), dto.getAccessSecret(), dto.getStsToken())
                        : new Client(host, dto.getAccessKey(), dto.getAccessSecret());
                clientCache.put(effectiveRegion, client);
                return client;
            } catch (Exception e) {
                log.warn("Build SLS Client failed, regionId={}", effectiveRegion, e);
                return null;
            }
        }
    }

    public String resolveRegionId() {
        return Optional.ofNullable(webPropertiesRepository.findById(REGION_ID_KEY).orElse(null))
                .map(WebProperties::getProV)
                .filter(StringUtils::hasText)
                .map(String::trim)
                .orElse(DEFAULT_REGION);
    }

    /**
     * 凭证更新后调用，使下次 {@link #getClient(String)} 使用新凭证重新构建。
     */
    @PreDestroy
    public synchronized void clearCache() {
        clientCache.values().forEach(Client::shutdown);
        clientCache.clear();
    }
}
