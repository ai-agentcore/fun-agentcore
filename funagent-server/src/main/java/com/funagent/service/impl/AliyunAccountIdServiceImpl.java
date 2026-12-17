package com.funagent.service.impl;

import com.aliyun.sts20150401.Client;
import com.aliyun.teautil.models.RuntimeOptions;
import com.aliyun.teaopenapi.models.Config;
import com.funagent.core.exception.BusinessException;
import com.funagent.core.exception.ErrorCode;
import com.funagent.service.AliyunAccountIdService;
import java.util.Optional;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * 通过阿里云 STS GetCallerIdentity 获取当前凭证对应的 AccountId。
 */
@Slf4j
@Service
public class AliyunAccountIdServiceImpl implements AliyunAccountIdService {

    private static final String STS_ENDPOINT_TEMPLATE = "sts.%s.aliyuncs.com";

    @Override
    public Optional<String> getAccountId(String accessKey, String accessSecret, String stsToken, String regionId) {
        if (!StringUtils.hasText(accessKey) || !StringUtils.hasText(accessSecret)) {
            return Optional.empty();
        }
        if (!StringUtils.hasText(regionId)) {
            log.warn("regionId is required for getAccountId");
            return Optional.empty();
        }
        try {
            String endpoint = String.format(STS_ENDPOINT_TEMPLATE, regionId.trim());
            Client client = createStsClient(accessKey, accessSecret, stsToken, endpoint);
            com.aliyun.sts20150401.models.GetCallerIdentityResponse resp =
                    client.getCallerIdentityWithOptions(new RuntimeOptions());
            if (resp == null || resp.getBody() == null) {
                return Optional.empty();
            }
            String accountId = resp.getBody().getAccountId();
            return Optional.ofNullable(accountId).filter(StringUtils::hasText);
        } catch (Exception e) {
            log.error("GetCallerIdentity failed, cannot resolve accountId", e);
            throw new BusinessException(ErrorCode.INVALID_PARAMETER, "ak校验失败，请确保填写了正确的ak信息，并确保vpc已开通公网访问能力");
        }
    }

    /**
     * 使用给定凭证创建 STS Client（仅用于 GetCallerIdentity，不缓存）。
     */
    private static Client createStsClient(String accessKey, String accessSecret, String stsToken, String endpoint) throws Exception {
        Config config = new Config()
                .setAccessKeyId(accessKey)
                .setAccessKeySecret(accessSecret)
                .setEndpoint(endpoint);
        if (StringUtils.hasText(stsToken)) {
            config.setSecurityToken(stsToken);
        }
        return new Client(config);
    }
}
