package com.funagent.dto.result.agentcore.chat;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class LlmSessionResult {

    private String id;
    private String workspaceId;
    private String agentId;
    private String agentName;
    private String sessionId;
    private String firstInput;
    private Long startTime;
    private Long endTime;
    private Long createdAt;
    private Long updatedAt;
    private List<ChatMessageResult> messages;
}
