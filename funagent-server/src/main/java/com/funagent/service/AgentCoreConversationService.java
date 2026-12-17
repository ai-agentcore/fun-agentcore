package com.funagent.service;

import com.funagent.dto.params.agentcore.chat.AgentChatParam;
import com.funagent.dto.result.agentcore.chat.AgentSessionSummaryPageResult;
import com.funagent.dto.result.agentcore.chat.LlmSessionPageResult;
import com.funagent.dto.result.agentcore.chat.LlmSessionResult;
import java.io.OutputStream;
import java.net.URI;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Getter;

public interface AgentCoreConversationService {

    AgentSessionSummaryPageResult listAgentSummaries(
            String workspaceId, int pageNumber, int pageSize);

    LlmSessionPageResult listSessions(
            String workspaceId, String agentId, int pageNumber, int pageSize);

    LlmSessionResult getSession(String workspaceId, String sessionId);

    PreparedChat prepareChat(String workspaceId, String sessionId, AgentChatParam param);

    void streamChat(PreparedChat preparedChat, OutputStream outputStream);

    void stopChat(String workspaceId, String sessionId, String runId);

    @Getter
    @AllArgsConstructor
    class PreparedChat {

        private final String userId;
        private final String workspaceId;
        private final String agentId;
        private final String agentName;
        private final String sessionId;
        private final String runId;
        private final URI invocationUri;
        private final Map<String, String> headers;
        private final String requestBody;
    }
}
