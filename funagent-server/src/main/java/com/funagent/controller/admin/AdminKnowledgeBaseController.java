package com.funagent.controller.admin;

import com.funagent.core.annotation.AdminAuth;
import com.funagent.dto.params.agentcore.knowledgebase.ListKnowledgeBasesParam;
import com.funagent.dto.result.agentcore.AgentCorePageResult;
import com.funagent.dto.result.agentcore.knowledgebase.KnowledgeBaseResult;
import com.funagent.service.AgentCoreKnowledgeBaseApi;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import javax.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/manage/resources/workspaces/{workspaceId}/knowledge-bases")
@RequiredArgsConstructor
@AdminAuth
@Tag(name = "管理员-原生知识库目录")
public class AdminKnowledgeBaseController {
    private final AgentCoreKnowledgeBaseApi api;

    @GetMapping
    @Operation(operationId = "adminListKnowledgeBases", summary = "查询工作空间原生知识库目录")
    public AgentCorePageResult<KnowledgeBaseResult> listKnowledgeBases(
            @PathVariable String workspaceId, @Valid ListKnowledgeBasesParam request) {
        return api.listKnowledgeBases(workspaceId, request);
    }
}
