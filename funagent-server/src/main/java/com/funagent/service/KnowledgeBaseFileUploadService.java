package com.funagent.service;

import com.funagent.dto.params.agentcore.knowledgebase.BeginAssetUploadParam;
import com.funagent.dto.result.agentcore.knowledgebase.AssetResult;
import org.springframework.web.multipart.MultipartFile;

public interface KnowledgeBaseFileUploadService {
    AssetResult upload(String workspaceId, String knowledgeBaseId, String clientToken,
            BeginAssetUploadParam params, MultipartFile file);
}
