package com.funagent.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 启动时校验必需的环境变量（必须由系统环境变量提供，不能仅依赖 application.yml 默认值），
 * 缺失则抛出异常导致启动失败。参见 README.md 配置说明。
 */
@Component
@Order(1)
public class RequiredEnvValidator implements ApplicationRunner {

    private static final List<String> REQUIRED_ENV_KEYS = Arrays.asList(
            "DB_HOST", "DB_PORT", "DB_NAME", "DB_USERNAME", "DB_PASSWORD",
            "JWT_SECRET", "JWT_EXPIRATION", "REGION_ID"
    );

    @Override
    public void run(ApplicationArguments args) {
        List<String> missing = new ArrayList<>();
        for (String key : REQUIRED_ENV_KEYS) {
            String value = System.getenv(key);
            if (!StringUtils.hasText(value)) {
                missing.add(key);
            }
        }
        if (!missing.isEmpty()) {
            throw new IllegalStateException(
                    "缺少必需的环境变量，服务无法启动。请配置: " + String.join(", ", missing) + "。参见 README.md 配置说明。");
        }
    }
}
