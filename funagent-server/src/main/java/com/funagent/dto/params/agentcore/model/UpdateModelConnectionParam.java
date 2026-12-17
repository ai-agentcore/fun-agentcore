package com.funagent.dto.params.agentcore.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Map;
import lombok.Data;
import lombok.NoArgsConstructor;

/** FunAgent-owned mirror of AgentCore UpdateModelConnectionRequest.UpdateModelConnectionRequestBody. */
@Data
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "AgentCore UpdateModelConnectionParam contract owned by FunAgent")
public class UpdateModelConnectionParam {

    private List<String> apiKeys;
    private String description;
    private String endpoint;
    private String name;
    private String protocol;
    private String providerType;

}
