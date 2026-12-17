package com.funagent.dto.result.agentcore.agent;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** FunAgent aggregate view shared by ManagedAgent, CustomAgent and ExternalAgent. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "三类 Agent 的统一列表摘要")
public class AgentSummaryResult {

    private String agentId;
    private String type;
    private String name;
    private String description;
    private String status;
    private Long latestSpecVersion;
    private String createMode;
    private String runtime;
    private String deployType;
    private String createdAt;
    private String updatedAt;
}
