package com.funagent.dto.result.agentcore.chat;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AgentSessionSummaryPageResult {

    private List<AgentSessionSummaryResult> data;
    private Integer pageNumber;
    private Integer pageSize;
    private Long total;
}
