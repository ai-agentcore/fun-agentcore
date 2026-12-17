package com.funagent.config;

import com.funagent.service.AdministratorService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/**
 * 启动时根据环境与配置同步管理员：库中无记录则插入一条；已有记录则更新 created_at 最早一条的 username 与 password_hash（若目标用户名已被其他行占用则先重命名占用行）。
 * 配置项：app.admin.init.username、app.admin.init.password（可由环境变量 ADMIN_NAME、ADMIN_SECRET 等注入；为空则跳过）。
 */
@Slf4j
@Component
@Order(2)
@RequiredArgsConstructor
public class AdminInitRunner implements ApplicationRunner {

    @Value("${app.admin.init.username:}")
    private String initUsername;

    @Value("${app.admin.init.password:}")
    private String initPassword;

    private final AdministratorService administratorService;

    @Override
    public void run(ApplicationArguments args) {
        try {
            if (!StringUtils.hasText(initUsername) || !StringUtils.hasText(initPassword)) {
                log.info("Admin init skipped: app.admin.init.username or app.admin.init.password not set");
                return;
            }
            administratorService.syncAdminFromInitConfig(initUsername.trim(), initPassword);
            log.info("Synchronized administrator from config: username={}", initUsername);
        } catch (Exception e) {
            log.warn("Admin init failed", e);
        }
    }
}
