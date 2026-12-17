package com.funagent.service.impl;

import static com.funagent.mapper.agentcore.AgentCoreDtoMapper.page;
import static com.funagent.mapper.agentcore.AgentCoreDtoMapper.result;

import com.aliyun.agentcore20260804.models.*;
import com.aliyun.tea.TeaModel;
import com.aliyun.teautil.models.RuntimeOptions;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.funagent.client.AgentCoreClientFactory;
import com.funagent.dto.params.agentcore.knowledgebase.*;
import com.funagent.dto.result.agentcore.AgentCorePageResult;
import com.funagent.dto.result.agentcore.knowledgebase.*;
import com.funagent.service.AgentCoreKnowledgeBaseApi;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import org.springframework.stereotype.Service;

/** Calls the generated AgentCore knowledge base SDK behind FunAgent-owned contracts. */
@Service
@RequiredArgsConstructor
public class AgentCoreKnowledgeBaseSdkApi implements AgentCoreKnowledgeBaseApi {
    private final AgentCoreClientFactory clientFactory;
    private final ObjectMapper objectMapper;
    private static final TypeReference<Map<String, Object>> MAP = new TypeReference<>() {};

    @Override
    @SneakyThrows
    public AgentCorePageResult<KnowledgeBaseResult> listKnowledgeBases(String workspaceId, ListKnowledgeBasesParam request) {
        return page(clientFactory.requireClient().listKnowledgeBasesWithOptions(workspaceId,
                sdk(request, new ListKnowledgeBasesRequest()), Map.of(), runtime()), KnowledgeBaseResult.class);
    }

    @Override
    @SneakyThrows
    public KnowledgeBaseResult createKnowledgeBase(String workspaceId, String clientToken, CreateKnowledgeBaseParam body) {
        var request = new CreateKnowledgeBaseRequest().setClientToken(clientToken)
                .setBody(sdk(body, new CreateKnowledgeBaseRequest.CreateKnowledgeBaseRequestBody()));
        return result(clientFactory.requireClient().createKnowledgeBaseWithOptions(
                workspaceId, request, Map.of(), runtime()), KnowledgeBaseResult.class);
    }

    @Override
    @SneakyThrows
    public KnowledgeBaseResult getKnowledgeBase(String workspaceId, String knowledgeBaseId) {
        return result(clientFactory.requireClient().getKnowledgeBaseWithOptions(workspaceId, knowledgeBaseId,
                new GetKnowledgeBaseRequest(), Map.of(), runtime()), KnowledgeBaseResult.class);
    }

    @Override
    @SneakyThrows
    public KnowledgeBaseResult updateKnowledgeBase(String workspaceId, String knowledgeBaseId,
            String clientToken, UpdateKnowledgeBaseParam body) {
        Map<String, Object> values = objectMapper.convertValue(body, MAP);
        var sdkBody = TeaModel.build(values, new UpdateKnowledgeBaseRequest.UpdateKnowledgeBaseRequestBody());
        // The SDK uses an empty string to clear a description and omits null fields.
        // Preserve FunAgent's explicit-null clear instruction without changing its public DTO.
        if (values.containsKey("description") && values.get("description") == null) {
            sdkBody.setDescription("");
        }
        var request = new UpdateKnowledgeBaseRequest().setClientToken(clientToken).setBody(sdkBody);
        return result(clientFactory.requireClient().updateKnowledgeBaseWithOptions(
                workspaceId, knowledgeBaseId, request, Map.of(), runtime()), KnowledgeBaseResult.class);
    }

    @Override
    @SneakyThrows
    public KnowledgeBaseResult deleteKnowledgeBase(String workspaceId, String knowledgeBaseId) {
        return result(clientFactory.requireClient().deleteKnowledgeBaseWithOptions(workspaceId, knowledgeBaseId,
                new DeleteKnowledgeBaseRequest(), Map.of(), runtime()), KnowledgeBaseResult.class);
    }

    @Override
    @SneakyThrows
    public BeginAssetUploadResult beginAssetUpload(String workspaceId, String knowledgeBaseId,
            String clientToken, BeginAssetUploadParam body) {
        var request = new BeginAssetUploadRequest().setClientToken(clientToken)
                .setBody(sdk(body, new BeginAssetUploadRequest.BeginAssetUploadRequestBody()));
        return result(clientFactory.requireClient().beginAssetUploadWithOptions(
                workspaceId, knowledgeBaseId, request, Map.of(), runtime()), BeginAssetUploadResult.class);
    }

    @Override
    @SneakyThrows
    public AssetResult completeAssetUpload(String workspaceId, String knowledgeBaseId, String assetId,
            CompleteAssetUploadParam body) {
        var request = new CompleteAssetUploadRequest()
                .setBody(sdk(body, new CompleteAssetUploadRequest.CompleteAssetUploadRequestBody()));
        return result(clientFactory.requireClient().completeAssetUploadWithOptions(
                workspaceId, knowledgeBaseId, assetId, request, Map.of(), runtime()), AssetResult.class);
    }

    @Override
    @SneakyThrows
    public AgentCorePageResult<AssetResult> listAssets(String workspaceId, String knowledgeBaseId, ListAssetsParam request) {
        return page(clientFactory.requireClient().listAssetsWithOptions(workspaceId, knowledgeBaseId,
                sdk(request, new ListAssetsRequest()), Map.of(), runtime()), AssetResult.class);
    }

    @Override
    @SneakyThrows
    public AssetResult getAsset(String workspaceId, String knowledgeBaseId, String assetId) {
        return result(clientFactory.requireClient().getAssetWithOptions(workspaceId, knowledgeBaseId, assetId,
                new GetAssetRequest(), Map.of(), runtime()), AssetResult.class);
    }

    @Override
    @SneakyThrows
    public AssetResult updateAsset(String workspaceId, String knowledgeBaseId, String assetId, UpdateAssetParam body) {
        var request = new UpdateAssetRequest().setBody(sdk(body, new UpdateAssetRequest.UpdateAssetRequestBody()));
        return result(clientFactory.requireClient().updateAssetWithOptions(
                workspaceId, knowledgeBaseId, assetId, request, Map.of(), runtime()), AssetResult.class);
    }

    @Override
    @SneakyThrows
    public AssetResult deleteAsset(String workspaceId, String knowledgeBaseId, String assetId) {
        return result(clientFactory.requireClient().deleteAssetWithOptions(workspaceId, knowledgeBaseId, assetId,
                new DeleteAssetRequest(), Map.of(), runtime()), AssetResult.class);
    }

    @Override
    @SneakyThrows
    public AssetDownloadUrlResult getAssetDownloadUrl(String workspaceId, String knowledgeBaseId, String assetId) {
        return result(clientFactory.requireClient().getAssetDownloadUrlWithOptions(workspaceId, knowledgeBaseId, assetId,
                new GetAssetDownloadUrlRequest(), Map.of(), runtime()), AssetDownloadUrlResult.class);
    }

    @Override
    @SneakyThrows
    public AgentCorePageResult<ChunkResult> listChunks(String workspaceId, String knowledgeBaseId, ListChunksParam request) {
        return page(clientFactory.requireClient().listChunksWithOptions(workspaceId, knowledgeBaseId,
                sdk(request, new ListChunksRequest()), Map.of(), runtime()), ChunkResult.class);
    }

    @Override
    @SneakyThrows
    public ChunkResult getChunk(String workspaceId, String knowledgeBaseId, String assetId, Integer chunkSeq) {
        return result(clientFactory.requireClient().getChunkWithOptions(workspaceId, knowledgeBaseId, assetId,
                String.valueOf(chunkSeq), new GetChunkRequest(), Map.of(), runtime()), ChunkResult.class);
    }

    @Override
    @SneakyThrows
    public UpdateChunksResult updateChunk(String workspaceId, String knowledgeBaseId, String assetId,
            Integer chunkSeq, String clientToken, UpdateChunkParam body) {
        var request = new UpdateChunkRequest().setClientToken(clientToken)
                .setBody(sdk(body, new UpdateChunkRequest.UpdateChunkRequestBody()));
        return result(clientFactory.requireClient().updateChunkWithOptions(workspaceId, knowledgeBaseId, assetId,
                String.valueOf(chunkSeq), request, Map.of(), runtime()), UpdateChunksResult.class);
    }

    @Override
    @SneakyThrows
    public UpdateChunksResult updateChunks(String workspaceId, String knowledgeBaseId, String assetId, UpdateChunksParam body) {
        var request = new UpdateChunksRequest().setBody(sdk(body, new UpdateChunksRequest.UpdateChunksRequestBody()));
        return result(clientFactory.requireClient().updateChunksWithOptions(
                workspaceId, knowledgeBaseId, assetId, request, Map.of(), runtime()), UpdateChunksResult.class);
    }

    @Override
    @SneakyThrows
    public SearchKnowledgeBaseResult searchKnowledgeBase(String workspaceId, String knowledgeBaseId, SearchKnowledgeBaseParam body) {
        var request = new SearchKnowledgeBaseRequest()
                .setBody(sdk(body, new SearchKnowledgeBaseRequest.SearchKnowledgeBaseRequestBody()));
        return result(clientFactory.requireClient().searchKnowledgeBaseWithOptions(
                workspaceId, knowledgeBaseId, request, Map.of(), runtime()), SearchKnowledgeBaseResult.class);
    }

    private <T extends TeaModel> T sdk(Object source, T target) {
        return TeaModel.build(objectMapper.convertValue(source, MAP), target);
    }

    private static RuntimeOptions runtime() {
        return new RuntimeOptions().setAutoretry(false);
    }
}
