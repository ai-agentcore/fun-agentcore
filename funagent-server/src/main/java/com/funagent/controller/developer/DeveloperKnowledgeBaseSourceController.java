package com.funagent.controller.developer;

import com.funagent.core.annotation.DeveloperAuth;
import com.funagent.dto.params.agentcore.knowledgebasesource.*;
import com.funagent.dto.result.agentcore.knowledgebasesource.*;
import com.funagent.dto.result.agentcore.AgentCorePageResult;
import com.funagent.service.AgentCoreAccessControlService;
import com.funagent.service.KnowledgeBaseSourceApi;
import com.funagent.support.enums.AgentCoreResourceType;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import javax.validation.Valid;
import javax.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/developer/workspaces/{workspaceId}/knowledge-bases/{knowledgeBaseId}/sources")
@RequiredArgsConstructor
@DeveloperAuth
@Tag(name = "知识库外部来源", description = "已有知识库的 OSS 和飞书来源管理")
public class DeveloperKnowledgeBaseSourceController {
    private final KnowledgeBaseSourceApi api;
    private final AgentCoreAccessControlService access;

    @Operation(operationId = "createSource", summary = "创建知识库来源")
    @PostMapping
    public CreateKnowledgeBaseSourceResult createSource(@PathVariable String workspaceId, @PathVariable String knowledgeBaseId, @RequestBody @Valid CreateKnowledgeBaseSourceParam request) {
        access.assertCurrentUserResourceAccess(workspaceId, AgentCoreResourceType.KNOWLEDGE_BASE, knowledgeBaseId);
        return api.createSource(workspaceId, knowledgeBaseId, request);
    }

    @Operation(operationId = "listSources", summary = "查询知识库来源")
    @GetMapping
    public AgentCorePageResult<KnowledgeBaseSourceResult> listSources(@PathVariable String workspaceId, @PathVariable String knowledgeBaseId, @Valid ListKnowledgeBaseSourcesParam request) {
        access.assertCurrentUserResourceAccess(workspaceId, AgentCoreResourceType.KNOWLEDGE_BASE, knowledgeBaseId);
        return api.listSources(workspaceId, knowledgeBaseId, request);
    }

    @Operation(operationId = "getSource", summary = "查询知识库来源详情")
    @GetMapping("/{sourceName}")
    public KnowledgeBaseSourceResult getSource(@PathVariable String workspaceId, @PathVariable String knowledgeBaseId, @PathVariable String sourceName, HttpServletResponse response) {
        access.assertCurrentUserResourceAccess(workspaceId, AgentCoreResourceType.KNOWLEDGE_BASE, knowledgeBaseId);
        response.setHeader("Cache-Control", "no-store");
        return api.getSource(workspaceId, knowledgeBaseId, sourceName);
    }

    @Operation(operationId = "updateSource", summary = "更新知识库来源")
    @PutMapping("/{sourceName}")
    public void updateSource(@PathVariable String workspaceId, @PathVariable String knowledgeBaseId, @PathVariable String sourceName, @RequestBody @Valid UpdateKnowledgeBaseSourceParam request) {
        access.assertCurrentUserResourceAccess(workspaceId, AgentCoreResourceType.KNOWLEDGE_BASE, knowledgeBaseId);
        api.updateSource(workspaceId, knowledgeBaseId, sourceName, request);
    }

    @Operation(operationId = "startSource", summary = "启动知识库来源")
    @PostMapping("/{sourceName}/start")
    public void startSource(@PathVariable String workspaceId, @PathVariable String knowledgeBaseId, @PathVariable String sourceName) {
        access.assertCurrentUserResourceAccess(workspaceId, AgentCoreResourceType.KNOWLEDGE_BASE, knowledgeBaseId);
        api.startSource(workspaceId, knowledgeBaseId, sourceName);
    }

    @Operation(operationId = "pauseSource", summary = "暂停知识库来源")
    @PostMapping("/{sourceName}/pause")
    public void pauseSource(@PathVariable String workspaceId, @PathVariable String knowledgeBaseId, @PathVariable String sourceName) {
        access.assertCurrentUserResourceAccess(workspaceId, AgentCoreResourceType.KNOWLEDGE_BASE, knowledgeBaseId);
        api.pauseSource(workspaceId, knowledgeBaseId, sourceName);
    }

    @Operation(operationId = "deleteSource", summary = "删除知识库来源")
    @DeleteMapping("/{sourceName}")
    public void deleteSource(@PathVariable String workspaceId, @PathVariable String knowledgeBaseId, @PathVariable String sourceName) {
        access.assertCurrentUserResourceAccess(workspaceId, AgentCoreResourceType.KNOWLEDGE_BASE, knowledgeBaseId);
        api.deleteSource(workspaceId, knowledgeBaseId, sourceName);
    }

}
