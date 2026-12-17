package com.funagent.client;

import com.aliyun.sdk.service.oss2.OSSClient;
import com.aliyun.sdk.service.oss2.OSSClientBuilder;
import com.aliyun.sdk.service.oss2.credentials.StaticCredentialsProvider;
import com.funagent.dto.KeyCredentialDto;
import com.funagent.entity.WebProperties;
import com.funagent.repository.WebPropertiesRepository;
import com.funagent.service.KeyCredentialService;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import javax.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/**
 * 使用 {@code com.aliyun:alibabacloud-oss-v2} 构建 {@link OSSClient}，按 region 缓存。
 * 凭证通过 /system/settings/credentials 更新后需调用 {@link #clearCache()}。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OssClientFactory {

    private static final String REGION_ID_KEY = "regionId";
    private static final String DEFAULT_REGION_ID = "cn-hangzhou";

    private final KeyCredentialService keyCredentialService;
    private final WebPropertiesRepository webPropertiesRepository;

    private final Map<String, OSSClient> cacheByRegion = new ConcurrentHashMap<>();

    public String resolveRegionId() {
        return Optional.ofNullable(webPropertiesRepository.findById(REGION_ID_KEY).orElse(null))
                .map(WebProperties::getProV)
                .filter(StringUtils::hasText)
                .map(String::trim)
                .orElse(DEFAULT_REGION_ID);
    }

    /**
     * 获取 OSS 客户端；地域来自 web_properties 的 regionId（缺省 cn-hangzhou）。
     * 无凭证或构建失败时返回 null。
     */
    public synchronized OSSClient getClient() {
        String region = resolveRegionId().trim();
        OSSClient cached = cacheByRegion.get(region);
        if (cached != null) {
            return cached;
        }
        KeyCredentialDto dto = keyCredentialService.getDecrypted();
        if (dto == null || !StringUtils.hasText(dto.getAccessKey()) || !StringUtils.hasText(dto.getAccessSecret())) {
            return null;
        }
        synchronized (this) {
            cached = cacheByRegion.get(region);
            if (cached != null) {
                return cached;
            }
            try {
                StaticCredentialsProvider credentialsProvider = StringUtils.hasText(dto.getStsToken())
                        ? new StaticCredentialsProvider(
                                dto.getAccessKey().trim(), dto.getAccessSecret().trim(), dto.getStsToken().trim())
                        : new StaticCredentialsProvider(dto.getAccessKey().trim(), dto.getAccessSecret().trim());
                OSSClientBuilder builder = OSSClient.newBuilder()
                        .region(region)
                        .credentialsProvider(credentialsProvider)
                        .useApacheHttpClient4(true);
                OSSClient client = builder.build();
                cacheByRegion.put(region, client);
                return client;
            } catch (Exception e) {
                log.warn("Build OSS client failed, region={}", region, e);
                return null;
            }
        }
    }

    @PreDestroy
    public synchronized void clearCache() {
        cacheByRegion.values().forEach(client -> {
            try {
                client.close();
            } catch (Exception e) {
                log.warn("Closing cached OSS client failed", e);
            }
        });
        cacheByRegion.clear();
    }
}
