package com.funagent.controller.developer;

import com.funagent.core.annotation.DeveloperAuth;
import com.funagent.dto.params.agentcore.chat.AgentChatParam;
import com.funagent.dto.result.agentcore.chat.AgentSessionSummaryPageResult;
import com.funagent.dto.result.agentcore.chat.LlmSessionPageResult;
import com.funagent.dto.result.agentcore.chat.LlmSessionResult;
import com.funagent.service.AgentCoreConversationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import javax.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

@Tag(name = "FunAgent 对话", description = "工作空间隔离的 Agent 调用代理与会话历史")
@RestController
@RequestMapping("/developer/workspaces/{workspaceId}/llm-sessions")
@RequiredArgsConstructor
@DeveloperAuth
public class DeveloperAgentCoreConversationController {

    private final AgentCoreConversationService conversationService;

    @Operation(operationId = "listChatAgents", summary = "查询有会话历史的 Agent")
    @GetMapping("/agents")
    public AgentSessionSummaryPageResult listAgentSummaries(
            @PathVariable String workspaceId,
            @RequestParam(defaultValue = "1") int pageNumber,
            @RequestParam(defaultValue = "20") int pageSize) {
        return conversationService.listAgentSummaries(workspaceId, pageNumber, pageSize);
    }

    @Operation(operationId = "listLlmSessions", summary = "查询 Agent 会话历史")
    @GetMapping
    public LlmSessionPageResult listSessions(
            @PathVariable String workspaceId,
            @RequestParam String agentId,
            @RequestParam(defaultValue = "1") int pageNumber,
            @RequestParam(defaultValue = "20") int pageSize) {
        return conversationService.listSessions(
                workspaceId, agentId, pageNumber, pageSize);
    }

    @Operation(operationId = "getLlmSession", summary = "查询会话详情")
    @GetMapping("/{sessionId}")
    public LlmSessionResult getSession(
            @PathVariable String workspaceId, @PathVariable String sessionId) {
        return conversationService.getSession(workspaceId, sessionId);
    }

    @Operation(operationId = "chatWithAgent", summary = "通过 FunAgent 代理 AG-UI 流式对话")
    @PostMapping(value = "/{sessionId}/chat", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public ResponseEntity<StreamingResponseBody> chat(
            @PathVariable String workspaceId,
            @PathVariable String sessionId,
            @RequestBody @Valid AgentChatParam body) {
        AgentCoreConversationService.PreparedChat prepared =
                conversationService.prepareChat(workspaceId, sessionId, body);
        StreamingResponseBody stream = outputStream ->
                conversationService.streamChat(prepared, outputStream);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(MediaType.TEXT_EVENT_STREAM_VALUE))
                .header("X-FunAgent-Run-ID", prepared.getRunId())
                .body(stream);
    }

    @Operation(operationId = "stopAgentRun", summary = "停止当前 AG-UI Run")
    @PostMapping("/{sessionId}/runs/{runId}/stop")
    public void stop(
            @PathVariable String workspaceId,
            @PathVariable String sessionId,
            @PathVariable String runId) {
        conversationService.stopChat(workspaceId, sessionId, runId);
    }
}
