package com.funagent.config;

import com.funagent.entity.WebProperties;
import com.funagent.repository.WebPropertiesRepository;
import java.time.LocalDateTime;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/**
 * 启动时解析并校验 regionId，必要时写入 web_properties。
 * <ul>
 *   <li>优先读取数据库 web_properties（pro_k = "regionId"）；未设置则读取环境变量 REGION_ID。</li>
 *   <li>若数据库和环境变量均无有效值，则抛出异常，启动失败，提示在环境变量中配置 REGION_ID。</li>
 *   <li>若数据库中已有 regionId，则不更新；若没有，则用当前解析到的值（来自环境变量）写入 web_properties。</li>
 * </ul>
 */
@Slf4j
@Component
@Order(2)
@RequiredArgsConstructor
public class RegionIdInitializer implements ApplicationRunner {

    public static final String REGION_ID_KEY = "regionId";

    private final WebPropertiesRepository webPropertiesRepository;

    @Override
    public void run(ApplicationArguments args) {
        Optional<WebProperties> existing = webPropertiesRepository.findById(REGION_ID_KEY);
        String fromDb = existing
                .map(WebProperties::getProV)
                .filter(StringUtils::hasText)
                .map(String::trim)
                .orElse(null);

        String fromEnv = System.getenv("REGION_ID");
        if (StringUtils.hasText(fromEnv)) {
            fromEnv = fromEnv.trim();
        } else {
            fromEnv = null;
        }

        String effectiveRegionId = StringUtils.hasText(fromDb) ? fromDb : fromEnv;

        if (!StringUtils.hasText(effectiveRegionId)) {
            throw new IllegalStateException(
                    "需要在环境变量中配置 REGION_ID 并重新启动。示例: export REGION_ID=cn-hangzhou");
        }

        if (existing.isPresent() && StringUtils.hasText(existing.get().getProV())) {
            log.debug("web_properties.{} already exists, skip update", REGION_ID_KEY);
            return;
        }

        LocalDateTime now = LocalDateTime.now();
        webPropertiesRepository.save(WebProperties.builder()
                .proK(REGION_ID_KEY)
                .proV(effectiveRegionId)
                .createdAt(now)
                .updatedAt(now)
                .build());
        log.info("Initialized web_properties.{} = {}", REGION_ID_KEY, effectiveRegionId);
    }
}
