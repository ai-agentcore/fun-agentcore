package com.funagent.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "aliyun.fc")
public class FcProperties {

    /**
     * FC 3.0 OpenAPI 端点；不配置时使用 {@code {ALIYUN_UID}.{regionId}.fc.aliyuncs.com}（UID 与 regionId 来自 web_properties）。
     */
    private String endpoint;
}
