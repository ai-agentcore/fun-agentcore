package com.funagent.controller.developer;

import com.funagent.dto.params.agentcore.knowledgebase.*;
import com.funagent.dto.result.agentcore.knowledgebase.*;
import com.funagent.dto.result.agentcore.AgentCorePageResult;
import com.funagent.core.annotation.DeveloperAuth;
import com.funagent.service.AgentCoreKnowledgeBaseApi;
import com.funagent.service.AgentCoreAccessControlService;
import com.funagent.support.enums.AgentCoreResourceType;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import javax.validation.Valid;
import javax.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@Tag(name = "原生知识库", description = "工作空间内的知识库、文档、分片和检索")
@RestController
@RequestMapping("/developer/workspaces/{workspaceId}/knowledge-bases")
@RequiredArgsConstructor
@DeveloperAuth
public class DeveloperAgentCoreKnowledgeBaseController {
    private final AgentCoreKnowledgeBaseApi api;
    private final AgentCoreAccessControlService access;

    @Operation(operationId = "listKnowledgeBases", summary = "查询知识库列表")
    @GetMapping
    public AgentCorePageResult<KnowledgeBaseResult> listKnowledgeBases(@PathVariable String workspaceId, @Valid ListKnowledgeBasesParam request) {
        boolean all = access.hasCurrentUserAllResourceAccess(workspaceId);
        Set<String> allowed = access.getCurrentUserEffectiveResourceIds(workspaceId, AgentCoreResourceType.KNOWLEDGE_BASE);
        AgentCorePageResult<KnowledgeBaseResult> page = api.listKnowledgeBases(workspaceId, request);
        List<KnowledgeBaseResult> items = page.getItems().stream()
                .filter(item -> all || allowed.contains(item.getKnowledgeBaseId())).collect(Collectors.toList());
        return AgentCorePageResult.of(items, page.getMaxResults(), page.getNextToken(), all ? page.getTotalCount() : null);
    }

    @Operation(operationId = "createKnowledgeBase", summary = "创建知识库")
    @PostMapping
    public KnowledgeBaseResult createKnowledgeBase(@PathVariable String workspaceId, @RequestParam(required = false) String clientToken, @RequestBody @Valid CreateKnowledgeBaseParam body) {
        return access.createCurrentUserResource(workspaceId, AgentCoreResourceType.KNOWLEDGE_BASE,
                () -> api.createKnowledgeBase(workspaceId, clientToken, body),
                KnowledgeBaseResult::getKnowledgeBaseId, KnowledgeBaseResult::getName);
    }

    @Operation(operationId = "getKnowledgeBase", summary = "查询知识库")
    @GetMapping("/{knowledgeBaseId}")
    public KnowledgeBaseResult getKnowledgeBase(@PathVariable String workspaceId, @PathVariable String knowledgeBaseId) {
        access.assertCurrentUserResourceAccess(workspaceId, AgentCoreResourceType.KNOWLEDGE_BASE, knowledgeBaseId);
        return api.getKnowledgeBase(workspaceId, knowledgeBaseId);
    }

    @Operation(operationId = "updateKnowledgeBase", summary = "更新知识库")
    @PatchMapping("/{knowledgeBaseId}")
    public KnowledgeBaseResult updateKnowledgeBase(@PathVariable String workspaceId, @PathVariable String knowledgeBaseId, @RequestParam(required = false) String clientToken, @RequestBody @Valid UpdateKnowledgeBaseParam body) {
        access.assertCurrentUserResourceAccess(workspaceId, AgentCoreResourceType.KNOWLEDGE_BASE, knowledgeBaseId);
        return api.updateKnowledgeBase(workspaceId, knowledgeBaseId, clientToken, body);
    }

    @Operation(operationId = "deleteKnowledgeBase", summary = "删除知识库")
    @DeleteMapping("/{knowledgeBaseId}")
    public KnowledgeBaseResult deleteKnowledgeBase(@PathVariable String workspaceId, @PathVariable String knowledgeBaseId) {
        access.assertCurrentUserResourceAccess(workspaceId, AgentCoreResourceType.KNOWLEDGE_BASE, knowledgeBaseId);
        KnowledgeBaseResult result = api.deleteKnowledgeBase(workspaceId, knowledgeBaseId);
        access.removeResource(workspaceId, AgentCoreResourceType.KNOWLEDGE_BASE, knowledgeBaseId);
        return result;
    }

    @Operation(operationId = "beginAssetUpload", summary = "申请知识库资产上传地址")
    @PostMapping("/{knowledgeBaseId}/assets/begin-upload")
    public BeginAssetUploadResult beginAssetUpload(@PathVariable String workspaceId, @PathVariable String knowledgeBaseId, @RequestParam(required = false) String clientToken, @RequestBody @Valid BeginAssetUploadParam body, HttpServletResponse response) {
        access.assertCurrentUserResourceAccess(workspaceId, AgentCoreResourceType.KNOWLEDGE_BASE, knowledgeBaseId);
        response.setHeader("Cache-Control", "no-store");
        return api.beginAssetUpload(workspaceId, knowledgeBaseId, clientToken, body);
    }

    @Operation(operationId = "completeAssetUpload", summary = "确认知识库资产上传")
    @PostMapping("/{knowledgeBaseId}/assets/{assetId}/complete-upload")
    public AssetResult completeAssetUpload(@PathVariable String workspaceId, @PathVariable String knowledgeBaseId, @PathVariable String assetId, @RequestBody @Valid CompleteAssetUploadParam body) {
        access.assertCurrentUserResourceAccess(workspaceId, AgentCoreResourceType.KNOWLEDGE_BASE, knowledgeBaseId);
        return api.completeAssetUpload(workspaceId, knowledgeBaseId, assetId, body);
    }

    @Operation(operationId = "listAssets", summary = "查询知识库资产列表")
    @GetMapping("/{knowledgeBaseId}/assets")
    public AgentCorePageResult<AssetResult> listAssets(@PathVariable String workspaceId, @PathVariable String knowledgeBaseId, @Valid ListAssetsParam request) {
        access.assertCurrentUserResourceAccess(workspaceId, AgentCoreResourceType.KNOWLEDGE_BASE, knowledgeBaseId);
        return api.listAssets(workspaceId, knowledgeBaseId, request);
    }

    @Operation(operationId = "getAsset", summary = "查询知识库资产")
    @GetMapping("/{knowledgeBaseId}/assets/{assetId}")
    public AssetResult getAsset(@PathVariable String workspaceId, @PathVariable String knowledgeBaseId, @PathVariable String assetId) {
        access.assertCurrentUserResourceAccess(workspaceId, AgentCoreResourceType.KNOWLEDGE_BASE, knowledgeBaseId);
        return api.getAsset(workspaceId, knowledgeBaseId, assetId);
    }

    @Operation(operationId = "updateAsset", summary = "更新知识库资产")
    @PatchMapping("/{knowledgeBaseId}/assets/{assetId}")
    public AssetResult updateAsset(@PathVariable String workspaceId, @PathVariable String knowledgeBaseId, @PathVariable String assetId, @RequestBody @Valid UpdateAssetParam body) {
        access.assertCurrentUserResourceAccess(workspaceId, AgentCoreResourceType.KNOWLEDGE_BASE, knowledgeBaseId);
        return api.updateAsset(workspaceId, knowledgeBaseId, assetId, body);
    }

    @Operation(operationId = "deleteAsset", summary = "删除知识库资产")
    @DeleteMapping("/{knowledgeBaseId}/assets/{assetId}")
    public AssetResult deleteAsset(@PathVariable String workspaceId, @PathVariable String knowledgeBaseId, @PathVariable String assetId) {
        access.assertCurrentUserResourceAccess(workspaceId, AgentCoreResourceType.KNOWLEDGE_BASE, knowledgeBaseId);
        return api.deleteAsset(workspaceId, knowledgeBaseId, assetId);
    }

    @Operation(operationId = "getAssetDownloadUrl", summary = "获取知识库资产下载地址")
    @GetMapping("/{knowledgeBaseId}/assets/{assetId}/download-url")
    public AssetDownloadUrlResult getAssetDownloadUrl(@PathVariable String workspaceId, @PathVariable String knowledgeBaseId, @PathVariable String assetId, HttpServletResponse response) {
        access.assertCurrentUserResourceAccess(workspaceId, AgentCoreResourceType.KNOWLEDGE_BASE, knowledgeBaseId);
        response.setHeader("Cache-Control", "no-store");
        return api.getAssetDownloadUrl(workspaceId, knowledgeBaseId, assetId);
    }

    @Operation(operationId = "listChunks", summary = "查询 Chunk 列表")
    @GetMapping("/{knowledgeBaseId}/chunks")
    public AgentCorePageResult<ChunkResult> listChunks(@PathVariable String workspaceId, @PathVariable String knowledgeBaseId, @Valid ListChunksParam request) {
        access.assertCurrentUserResourceAccess(workspaceId, AgentCoreResourceType.KNOWLEDGE_BASE, knowledgeBaseId);
        return api.listChunks(workspaceId, knowledgeBaseId, request);
    }

    @Operation(operationId = "getChunk", summary = "查询 Chunk")
    @GetMapping("/{knowledgeBaseId}/assets/{assetId}/chunks/{chunkSeq}")
    public ChunkResult getChunk(@PathVariable String workspaceId, @PathVariable String knowledgeBaseId, @PathVariable String assetId, @PathVariable Integer chunkSeq) {
        access.assertCurrentUserResourceAccess(workspaceId, AgentCoreResourceType.KNOWLEDGE_BASE, knowledgeBaseId);
        return api.getChunk(workspaceId, knowledgeBaseId, assetId, chunkSeq);
    }

    @Operation(operationId = "updateChunk", summary = "更新 Chunk")
    @PatchMapping("/{knowledgeBaseId}/assets/{assetId}/chunks/{chunkSeq}")
    public UpdateChunksResult updateChunk(@PathVariable String workspaceId, @PathVariable String knowledgeBaseId,
            @PathVariable String assetId, @PathVariable Integer chunkSeq,
            @Parameter(description = "修改 content 时必填；仅修改 enabled 时可省略")
            @RequestParam(required = false) String clientToken, @RequestBody @Valid UpdateChunkParam body) {
        access.assertCurrentUserResourceAccess(workspaceId, AgentCoreResourceType.KNOWLEDGE_BASE, knowledgeBaseId);
        return api.updateChunk(workspaceId, knowledgeBaseId, assetId, chunkSeq, clientToken, body);
    }

    @Operation(operationId = "updateChunks", summary = "批量启停 Chunk")
    @PatchMapping("/{knowledgeBaseId}/assets/{assetId}/chunks")
    public UpdateChunksResult updateChunks(@PathVariable String workspaceId, @PathVariable String knowledgeBaseId, @PathVariable String assetId, @RequestBody @Valid UpdateChunksParam body) {
        access.assertCurrentUserResourceAccess(workspaceId, AgentCoreResourceType.KNOWLEDGE_BASE, knowledgeBaseId);
        return api.updateChunks(workspaceId, knowledgeBaseId, assetId, body);
    }

    @Operation(operationId = "searchKnowledgeBase", summary = "检索知识库")
    @PostMapping("/{knowledgeBaseId}/search")
    public SearchKnowledgeBaseResult searchKnowledgeBase(@PathVariable String workspaceId, @PathVariable String knowledgeBaseId, @RequestBody @Valid SearchKnowledgeBaseParam body) {
        access.assertCurrentUserResourceAccess(workspaceId, AgentCoreResourceType.KNOWLEDGE_BASE, knowledgeBaseId);
        return api.searchKnowledgeBase(workspaceId, knowledgeBaseId, body);
    }

}
