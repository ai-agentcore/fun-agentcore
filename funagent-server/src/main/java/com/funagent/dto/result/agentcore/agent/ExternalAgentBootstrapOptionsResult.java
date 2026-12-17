package com.funagent.dto.result.agentcore.agent;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Map;
import lombok.Data;
import lombok.NoArgsConstructor;

/** FunAgent-owned mirror of AgentCore GetExternalAgentBootstrapOptionsResponseBody.GetExternalAgentBootstrapOptionsResponseBodyData. */
@Data
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "AgentCore ExternalAgentBootstrapOptionsResult contract owned by FunAgent")
public class ExternalAgentBootstrapOptionsResult {

    private String agentId;
    private List<NetworkOptions> networkOptions;
    private String workspaceId;

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class NetworkOptions {

        private Boolean available;
        private String networkType;

    }

}
