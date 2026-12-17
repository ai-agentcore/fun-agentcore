package com.funagent.service;

import com.funagent.dto.params.adminsettings.UpdateCredentialsParam;
import com.funagent.dto.result.adminsettings.CredentialsConfigResult;

public interface CredentialsConfigService {

    /**
     * 更新系统凭证（Access Key、Access Secret、STS Token）。
     */
    void updateCredentials(UpdateCredentialsParam param);

    /**
     * 获取凭证配置：查询 key_credential 表，access_key 解密返回，accessSecret 脱敏为 ******，
     * stsToken、aliyunUid 来自存储。
     */
    CredentialsConfigResult getCredentials();
}
