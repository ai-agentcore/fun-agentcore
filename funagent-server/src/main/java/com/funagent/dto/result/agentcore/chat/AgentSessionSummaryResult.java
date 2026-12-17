package com.funagent.dto.result.agentcore.chat;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AgentSessionSummaryResult {

    private String agentId;
    private String agentName;
    private Long chatCount;
    private Long latestChatTime;
}
