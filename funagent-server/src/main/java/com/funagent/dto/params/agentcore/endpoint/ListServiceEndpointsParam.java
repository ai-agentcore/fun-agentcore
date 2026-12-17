package com.funagent.dto.params.agentcore.endpoint;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Map;
import lombok.Data;
import lombok.NoArgsConstructor;

/** FunAgent-owned mirror of AgentCore ListServiceEndpointsRequest. */
@Data
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "AgentCore ListServiceEndpointsParam contract owned by FunAgent")
public class ListServiceEndpointsParam {

    private String agentId;
    private String agentVersion;
    private String collaborationComponent;
    private Integer maxResults;
    private String nextToken;
    private String resourceBindingId;
    private String status;
    private String targetType;

}
