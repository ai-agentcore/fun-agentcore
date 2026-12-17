package com.funagent.dto.params.agentcore.memory;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Map;
import lombok.Data;
import lombok.NoArgsConstructor;

/** FunAgent-owned mirror of AgentCore UpdateMemoryRuleRequest.UpdateMemoryRuleRequestBody. */
@Data
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "AgentCore UpdateMemoryRuleParam contract owned by FunAgent")
public class UpdateMemoryRuleParam {

    private String description;
    private Boolean enabled;
    private String name;
    private Strategy strategy;

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class Strategy {

        private String instruction;
        private String type;

    }

}
