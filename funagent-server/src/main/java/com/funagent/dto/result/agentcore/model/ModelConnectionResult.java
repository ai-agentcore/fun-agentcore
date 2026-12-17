package com.funagent.dto.result.agentcore.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Map;
import lombok.Data;
import lombok.NoArgsConstructor;

/** FunAgent-owned mirror of AgentCore GetModelConnectionResponseBody.GetModelConnectionResponseBodyData. */
@Data
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "AgentCore ModelConnectionResult contract owned by FunAgent")
public class ModelConnectionResult {

    private Integer apiKeyCount;
    private String connectionId;
    private String createdAt;
    private Boolean credentialConfigured;
    private String description;
    private String endpoint;
    private String name;
    private String protocol;
    private String providerType;
    private String regionId;
    private String status;
    private String statusReason;
    private String updatedAt;
    private String workspaceId;

}
