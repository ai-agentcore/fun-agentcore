package com.funagent.dto.result.agentcore.memory;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Map;
import lombok.Data;
import lombok.NoArgsConstructor;

/** FunAgent-owned mirror of AgentCore ListMemoryRulesResponseBody.ListMemoryRulesResponseBodyItems. */
@Data
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "AgentCore MemoryRuleListItemResult contract owned by FunAgent")
public class MemoryRuleListItemResult {

    private String createdAt;
    private String description;
    private Boolean enabled;
    private String memoryStoreId;
    private String name;
    private String ruleId;
    private Strategy strategy;
    private String updatedAt;

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class Strategy {

        private String instruction;
        private String type;

    }

}
