package com.funagent.dto.params.agentcore.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Map;
import lombok.Data;
import lombok.NoArgsConstructor;

/** FunAgent-owned mirror of AgentCore CreateModelConnectionRequest.CreateModelConnectionRequestBody. */
@Data
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "AgentCore CreateModelConnectionParam contract owned by FunAgent")
public class CreateModelConnectionParam {

    private List<String> apiKeys;
    private String description;
    private String endpoint;
    private String name;
    private String protocol;
    private String providerType;

}
