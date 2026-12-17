package com.funagent.service.impl;

import com.funagent.core.exception.OssFileUploadException;
import com.funagent.dto.params.agentcore.knowledgebase.BeginAssetUploadParam;
import com.funagent.dto.params.agentcore.knowledgebase.CompleteAssetUploadParam;
import com.funagent.dto.result.agentcore.knowledgebase.AssetResult;
import com.funagent.dto.result.agentcore.knowledgebase.BeginAssetUploadResult;
import com.funagent.service.AgentCoreKnowledgeBaseApi;
import com.funagent.service.KnowledgeBaseFileUploadService;
import com.funagent.service.SignedOssFileUploadService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
public class KnowledgeBaseFileUploadServiceImpl implements KnowledgeBaseFileUploadService {
    private final AgentCoreKnowledgeBaseApi api;
    private final SignedOssFileUploadService files;

    @Override
    public AssetResult upload(String workspaceId, String knowledgeBaseId, String clientToken,
            BeginAssetUploadParam params, MultipartFile file) {
        BeginAssetUploadResult ticket = api.beginAssetUpload(workspaceId, knowledgeBaseId, clientToken, params);
        if ("UPLOADING".equals(ticket.getStatus())) {
            try {
                files.transfer(ticket.getUploadUrl(), ticket.getHeaders(), file);
            } catch (OssFileUploadException error) {
                // A previous PUT can have succeeded before its response or Complete was lost.
                // This session's signed URL forbids overwrites; Complete validates the existing original.
                if (error.getStatusCode() != 409 || !"FileAlreadyExists".equals(error.getCode())) throw error;
            }
            return complete(workspaceId, knowledgeBaseId, ticket);
        }
        if ("PENDING".equals(ticket.getStatus()) && params.getSourceETag() == null) {
            return complete(workspaceId, knowledgeBaseId, ticket);
        }
        return api.getAsset(workspaceId, knowledgeBaseId, ticket.getAssetId());
    }

    private AssetResult complete(String workspaceId, String knowledgeBaseId, BeginAssetUploadResult ticket) {
        CompleteAssetUploadParam params = new CompleteAssetUploadParam();
        params.setUploadId(ticket.getUploadId());
        return api.completeAssetUpload(workspaceId, knowledgeBaseId, ticket.getAssetId(), params);
    }

}
