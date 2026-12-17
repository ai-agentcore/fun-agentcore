package com.funagent.dto.result.agentcore.agent;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Map;
import lombok.Data;
import lombok.NoArgsConstructor;

/** FunAgent-owned mirror of AgentCore ListManagedAgentsResponseBody.ListManagedAgentsResponseBodyItems. */
@Data
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "AgentCore ManagedAgentListItemResult contract owned by FunAgent")
public class ManagedAgentListItemResult {

    private String accessMode;
    private String accessScope;
    private String agentId;
    private String createMode;
    private String createdAt;
    private String deployType;
    private String description;
    private Harness harness;
    private Long latestSpecVersion;
    private String name;
    private String runtime;
    private String status;
    private String updatedAt;
    private String workspaceId;

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class Harness {

        private HarnessConfiguration configuration;
        private String type;

    }

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class HarnessConfiguration {

        private String connectorServiceAccountKey;
        private String connectorServiceAccountName;

    }

}
