package com.funagent.service;

import com.funagent.dto.result.admin.AdminResult;
import com.funagent.dto.result.common.AuthResult;

public interface AdministratorService {

    AuthResult login(String username, String password);

    boolean needInit();

    AdminResult initAdmin(String username, String password);

    /**
     * 启动时与配置对齐：无管理员则插入一条；仅一条则更新该条；多条则更新 created_at 最新一条的用户名与密码哈希。
     */
    void syncAdminFromInitConfig(String username, String password);

    AdminResult getAdministrator();

    void resetPassword(String oldPassword, String newPassword);
}
