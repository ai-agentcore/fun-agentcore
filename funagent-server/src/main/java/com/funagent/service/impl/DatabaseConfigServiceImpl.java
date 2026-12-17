package com.funagent.service.impl;

import com.funagent.dto.result.adminsettings.DatabaseConfigResult;
import com.funagent.service.DatabaseConfigService;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class DatabaseConfigServiceImpl implements DatabaseConfigService {

    private static final String KEY_HOST = "db.host";
    private static final String KEY_PORT = "db.port";
    private static final String KEY_NAME = "db.name";
    private static final String KEY_USERNAME = "db.username";
    private static final String KEY_PASSWORD = "db.password";

    private final Environment environment;

    public DatabaseConfigServiceImpl(Environment environment) {
        this.environment = environment;
    }

    @Override
    public DatabaseConfigResult getDatabaseConfig() {
        String host = environment.getProperty(KEY_HOST);
        String portStr = environment.getProperty(KEY_PORT);
        Integer port = null;
        if (StringUtils.hasText(portStr)) {
            try {
                port = Integer.parseInt(portStr.trim());
            } catch (NumberFormatException ignored) {
            }
        }
        String databaseName = environment.getProperty(KEY_NAME);
        String username = environment.getProperty(KEY_USERNAME);
        String password = environment.getProperty(KEY_PASSWORD);
        boolean passwordConfigured = StringUtils.hasText(password);

        return DatabaseConfigResult.builder()
                .host(host)
                .port(port)
                .databaseName(databaseName)
                .username(username)
                .passwordConfigured(passwordConfigured)
                .build();
    }
}
