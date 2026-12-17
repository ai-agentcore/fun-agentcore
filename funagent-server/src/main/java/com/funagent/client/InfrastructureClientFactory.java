package com.funagent.client;

import com.aliyun.teaopenapi.models.Config;
import com.funagent.core.exception.BusinessException;
import com.funagent.core.exception.ErrorCode;
import com.funagent.dto.KeyCredentialDto;
import com.funagent.entity.WebProperties;
import com.funagent.repository.WebPropertiesRepository;
import com.funagent.service.KeyCredentialService;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/** Typed OpenAPI clients using the configured cloud identity and region. */
@Component
@RequiredArgsConstructor
public class InfrastructureClientFactory {
    private final KeyCredentialService credentials;
    private final WebPropertiesRepository properties;

    @SneakyThrows
    public com.aliyun.vpc20160428.Client vpc() {
        return new com.aliyun.vpc20160428.Client(config("vpc"));
    }

    @SneakyThrows
    public com.aliyun.ecs20140526.Client ecs() {
        return new com.aliyun.ecs20140526.Client(config("ecs"));
    }

    @SneakyThrows
    public com.aliyun.nas20170626.Client nas() {
        return new com.aliyun.nas20170626.Client(config("nas"));
    }

    @SneakyThrows
    public com.aliyun.cr20181201.Client acr() {
        return new com.aliyun.cr20181201.Client(config("cr"));
    }

    public String regionId() {
        return properties.findById("regionId").map(WebProperties::getProV)
                .filter(StringUtils::hasText).map(String::trim).orElse("cn-hangzhou");
    }

    private Config config(String product) {
        KeyCredentialDto key = credentials.getDecrypted();
        if (key == null || !StringUtils.hasText(key.getAccessKey()) || !StringUtils.hasText(key.getAccessSecret())) {
            throw new BusinessException(ErrorCode.INVALID_PARAMETER, "请先在系统设置中配置访问密钥");
        }
        String region = regionId();
        return new Config().setAccessKeyId(key.getAccessKey()).setAccessKeySecret(key.getAccessSecret())
                .setSecurityToken(key.getStsToken()).setRegionId(region)
                .setEndpoint(product + "." + region + ".aliyuncs.com");
    }
}
