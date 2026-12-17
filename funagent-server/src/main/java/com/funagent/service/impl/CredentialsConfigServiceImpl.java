package com.funagent.service.impl;

import com.funagent.client.AgentCoreClientFactory;
import com.funagent.client.OssClientFactory;
import com.funagent.client.SlsLogClientFactory;
import com.funagent.dto.KeyCredentialDto;
import com.funagent.dto.params.adminsettings.UpdateCredentialsParam;
import com.funagent.dto.result.adminsettings.CredentialsConfigResult;
import com.funagent.entity.KeyCredential;
import com.funagent.entity.WebProperties;
import com.funagent.repository.KeyCredentialRepository;
import com.funagent.repository.WebPropertiesRepository;
import com.funagent.service.AliyunAccountIdService;
import com.funagent.service.CredentialsConfigService;
import com.funagent.service.KeyCredentialService;
import java.time.LocalDateTime;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class CredentialsConfigServiceImpl implements CredentialsConfigService {

    private static final String WEB_PROP_ALIYUN_UID = "ALIYUN_UID";
    private static final String WEB_PROP_REGION_ID = "regionId";
    private static final String DEFAULT_REGION_ID = "cn-hangzhou";

    private static final int ACCESS_KEY_PREFIX_VISIBLE_LENGTH = 5;
    private static final int ACCESS_KEY_SUFFIX_VISIBLE_LENGTH = 4;

    private final KeyCredentialService keyCredentialService;
    private final KeyCredentialRepository keyCredentialRepository;
    private final AgentCoreClientFactory agentCoreClientFactory;
    private final OssClientFactory ossClientFactory;
    private final SlsLogClientFactory slsLogClientFactory;
    private final WebPropertiesRepository webPropertiesRepository;
    private final AliyunAccountIdService aliyunAccountIdService;

    @Override
    public void updateCredentials(UpdateCredentialsParam param) {
        keyCredentialService.saveEncrypted(param);
        agentCoreClientFactory.clearCache();
        ossClientFactory.clearCache();
        slsLogClientFactory.clearCache();
        String aliyunUidToStore = resolveAliyunUid(param);
        if (StringUtils.hasText(aliyunUidToStore)) {
            saveAliyunUidToWebProperties(aliyunUidToStore.trim());
        }
    }

    /**
     * 优先使用请求中的 aliyunUid；未提供时通过 STS GetCallerIdentity 获取 accountId。
     */
    private String resolveAliyunUid(UpdateCredentialsParam param) {
        if (StringUtils.hasText(param.getAliyunUid())) {
            return param.getAliyunUid();
        }
        KeyCredentialDto dto = keyCredentialService.getDecrypted();
        if (dto == null) {
            return null;
        }
        String regionId = resolveRegionId();
        Optional<String> accountId = aliyunAccountIdService.getAccountId(
                dto.getAccessKey(), dto.getAccessSecret(), dto.getStsToken(), regionId);
        return accountId.orElse(null);
    }

    private String resolveRegionId() {
        return Optional.ofNullable(webPropertiesRepository.findById(WEB_PROP_REGION_ID).orElse(null))
                .map(WebProperties::getProV)
                .filter(StringUtils::hasText)
                .orElse(DEFAULT_REGION_ID);
    }

    private void saveAliyunUidToWebProperties(String aliyunUid) {
        LocalDateTime now = LocalDateTime.now();
        webPropertiesRepository.findById(WEB_PROP_ALIYUN_UID)
                .map(wp -> {
                    wp.setProV(aliyunUid);
                    wp.setUpdatedAt(now);
                    return webPropertiesRepository.save(wp);
                })
                .orElseGet(() -> webPropertiesRepository.save(WebProperties.builder()
                        .proK(WEB_PROP_ALIYUN_UID)
                        .proV(aliyunUid)
                        .createdAt(now)
                        .updatedAt(now)
                        .build()));
    }

    @Override
    public CredentialsConfigResult getCredentials() {
        KeyCredentialDto dto = keyCredentialService.getDecrypted();
        KeyCredential entity = keyCredentialRepository.findFirstByOrderByIdAsc().orElse(null);
        if (dto == null || entity == null) {
            return CredentialsConfigResult.builder()
                    .accessKey(null)
                    .accessSecret(null)
                    .stsToken(null)
                    .aliyunUid(null)
                    .createdAt(null)
                    .updatedAt(null)
                    .build();
        }
        String aliyunUid = webPropertiesRepository.findById(WEB_PROP_ALIYUN_UID)
                .map(WebProperties::getProV)
                .filter(StringUtils::hasText)
                .orElse(null);
        String maskedAccessKey = maskAccessKey(dto.getAccessKey());
        return CredentialsConfigResult.builder()
                .accessKey(maskedAccessKey)
                .accessSecret("******************")
                .stsToken(dto.getStsToken())
                .aliyunUid(aliyunUid)
                .createdAt(entity.getCreateAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }

    /**
     * accessKey 脱敏：展示前5位和后4位，中间用 * 代替。
     */
    private static String maskAccessKey(String accessKey) {
        if (accessKey == null) {
            return null;
        }
        int minLengthToMask = ACCESS_KEY_PREFIX_VISIBLE_LENGTH + ACCESS_KEY_SUFFIX_VISIBLE_LENGTH;
        if (accessKey.length() <= minLengthToMask) {
            return accessKey;
        }
        int maskLen = accessKey.length() - minLengthToMask;
        StringBuilder sb = new StringBuilder(accessKey.length());
        sb.append(accessKey, 0, ACCESS_KEY_PREFIX_VISIBLE_LENGTH);
        for (int i = 0; i < maskLen; i++) {
            sb.append('*');
        }
        sb.append(accessKey, accessKey.length() - ACCESS_KEY_SUFFIX_VISIBLE_LENGTH, accessKey.length());
        return sb.toString();
    }
}
