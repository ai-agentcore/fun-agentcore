package com.funagent.service;

import com.funagent.dto.params.agentcore.knowledgebase.*;
import com.funagent.dto.result.agentcore.knowledgebase.*;
import com.funagent.dto.result.agentcore.AgentCorePageResult;

/** FunAgent-owned knowledge base contracts, independent of generated SDK models. */
public interface AgentCoreKnowledgeBaseApi {
    AgentCorePageResult<KnowledgeBaseResult> listKnowledgeBases(String workspaceId, ListKnowledgeBasesParam request);

    KnowledgeBaseResult createKnowledgeBase(String workspaceId, String clientToken, CreateKnowledgeBaseParam body);

    KnowledgeBaseResult getKnowledgeBase(String workspaceId, String knowledgeBaseId);

    KnowledgeBaseResult updateKnowledgeBase(String workspaceId, String knowledgeBaseId, String clientToken, UpdateKnowledgeBaseParam body);

    KnowledgeBaseResult deleteKnowledgeBase(String workspaceId, String knowledgeBaseId);

    BeginAssetUploadResult beginAssetUpload(String workspaceId, String knowledgeBaseId, String clientToken, BeginAssetUploadParam body);

    AssetResult completeAssetUpload(String workspaceId, String knowledgeBaseId, String assetId, CompleteAssetUploadParam body);

    AgentCorePageResult<AssetResult> listAssets(String workspaceId, String knowledgeBaseId, ListAssetsParam request);

    AssetResult getAsset(String workspaceId, String knowledgeBaseId, String assetId);

    AssetResult updateAsset(String workspaceId, String knowledgeBaseId, String assetId, UpdateAssetParam body);

    AssetResult deleteAsset(String workspaceId, String knowledgeBaseId, String assetId);

    AssetDownloadUrlResult getAssetDownloadUrl(String workspaceId, String knowledgeBaseId, String assetId);

    AgentCorePageResult<ChunkResult> listChunks(String workspaceId, String knowledgeBaseId, ListChunksParam request);

    ChunkResult getChunk(String workspaceId, String knowledgeBaseId, String assetId, Integer chunkSeq);

    UpdateChunksResult updateChunk(String workspaceId, String knowledgeBaseId, String assetId, Integer chunkSeq, String clientToken, UpdateChunkParam body);

    UpdateChunksResult updateChunks(String workspaceId, String knowledgeBaseId, String assetId, UpdateChunksParam body);

    SearchKnowledgeBaseResult searchKnowledgeBase(String workspaceId, String knowledgeBaseId, SearchKnowledgeBaseParam body);

}
