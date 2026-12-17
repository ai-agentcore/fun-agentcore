package com.funagent.dto.result.agentcore.endpoint;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Map;
import lombok.Data;
import lombok.NoArgsConstructor;

/** FunAgent-owned mirror of AgentCore GetServiceEndpointApiKeyResponseBody.GetServiceEndpointApiKeyResponseBodyData. */
@Data
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "AgentCore ServiceEndpointApiKeyResult contract owned by FunAgent")
public class ServiceEndpointApiKeyResult {

    private String apiKey;
    private String apiKeyFingerprint;
    private String apiKeyName;
    private String apiKeySource;
    private String authenticationType;
    private String serviceEndpointId;
    private String workspaceId;

}
