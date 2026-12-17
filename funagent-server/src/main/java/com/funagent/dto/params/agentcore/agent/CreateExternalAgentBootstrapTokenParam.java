package com.funagent.dto.params.agentcore.agent;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Map;
import lombok.Data;
import lombok.NoArgsConstructor;

/** FunAgent-owned mirror of AgentCore CreateExternalAgentBootstrapTokenRequest. */
@Data
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "AgentCore CreateExternalAgentBootstrapTokenParam contract owned by FunAgent")
public class CreateExternalAgentBootstrapTokenParam {

    private String networkType;

}
