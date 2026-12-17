package com.funagent.dto.result.agentcore.agent;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Map;
import lombok.Data;
import lombok.NoArgsConstructor;

/** FunAgent-owned mirror of AgentCore ListExternalAgentsResponseBody.ListExternalAgentsResponseBodyItems. */
@Data
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "AgentCore ExternalAgentListItemResult contract owned by FunAgent")
public class ExternalAgentListItemResult {

    private String agentId;
    private String createMode;
    private String createdAt;
    private String deployType;
    private String description;
    private Long latestSpecVersion;
    private String name;
    private String runtime;
    private String status;
    private String updatedAt;
    private String workspaceId;

}
