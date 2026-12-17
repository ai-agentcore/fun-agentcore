package com.funagent.service;

import com.funagent.dto.result.adminsettings.DatabaseConfigResult;

/**
 * 数据库配置：从环境变量/启动配置中读取（只读，不落库）。
 */
public interface DatabaseConfigService {

    DatabaseConfigResult getDatabaseConfig();
}
