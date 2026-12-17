package com.funagent.service;

import com.funagent.dto.params.admin.CreateApiKeyParam;
import com.funagent.dto.params.admin.UpdateApiKeyParam;
import com.funagent.dto.result.admin.ApiKeyResult;
import java.util.List;

public interface AdminApiKeyService {

    ApiKeyResult createApiKey(String adminId, CreateApiKeyParam param);

    List<ApiKeyResult> listApiKeys(String adminId);

    ApiKeyResult updateApiKey(String adminId, String keyId, UpdateApiKeyParam param);

    void deleteApiKey(String adminId, String keyId);

    /**
     * 根据 API Key 认证：校验 key 有效性并返回关联的管理员 ID。
     * @return admin_id（即 administrator 表 id），若无效则返回 null
     */
    String authenticateByApiKey(String rawKey);
}
