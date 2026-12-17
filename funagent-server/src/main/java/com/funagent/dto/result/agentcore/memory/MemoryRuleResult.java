package com.funagent.dto.result.agentcore.memory;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Map;
import lombok.Data;
import lombok.NoArgsConstructor;

/** FunAgent-owned mirror of AgentCore GetMemoryRuleResponseBody.GetMemoryRuleResponseBodyData. */
@Data
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "AgentCore MemoryRuleResult contract owned by FunAgent")
public class MemoryRuleResult {

    private String createdAt;
    private String description;
    private Boolean enabled;
    private Long failedTaskCount;
    private String lastExecutedAt;
    private String lastTaskId;
    private String lastTaskStatus;
    private String memoryStoreId;
    private String name;
    private String ruleId;
    private Strategy strategy;
    private Long succeededTaskCount;
    private Long taskCount;
    private String updatedAt;

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class Strategy {

        private String instruction;
        private String type;

    }

}
