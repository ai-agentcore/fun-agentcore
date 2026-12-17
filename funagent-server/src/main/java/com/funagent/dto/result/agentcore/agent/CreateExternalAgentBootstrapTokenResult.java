package com.funagent.dto.result.agentcore.agent;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Map;
import lombok.Data;
import lombok.NoArgsConstructor;

/** FunAgent-owned mirror of AgentCore CreateExternalAgentBootstrapTokenResponseBody.CreateExternalAgentBootstrapTokenResponseBodyData. */
@Data
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "AgentCore CreateExternalAgentBootstrapTokenResult contract owned by FunAgent")
public class CreateExternalAgentBootstrapTokenResult {

    private String agentId;
    private String bootstrapToken;
    private Cms cms;
    private String networkType;
    private String tokenFingerprint;
    private String workspaceId;

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class Cms {

        private String endpoint;
        private String licenseKey;
        private String workspace;

    }

}
