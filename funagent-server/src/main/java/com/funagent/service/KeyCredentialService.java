package com.funagent.service;

import com.funagent.dto.KeyCredentialDto;
import com.funagent.dto.params.adminsettings.UpdateCredentialsParam;

/**
 * 密钥凭证：加密存储、解密读取。
 * 用于 key_credential 表，供 AgentCore SDK 客户端使用。
 */
public interface KeyCredentialService {

    /**
     * 使用 AES256 加密并写入 key_credential（单条记录，存在则更新）。
     */
    void saveEncrypted(UpdateCredentialsParam param);

    /**
     * 从 key_credential 读取并解密，返回明文 accessKey、accessSecret、stsToken。
     * 无记录时返回 null。
     */
    KeyCredentialDto getDecrypted();
}
