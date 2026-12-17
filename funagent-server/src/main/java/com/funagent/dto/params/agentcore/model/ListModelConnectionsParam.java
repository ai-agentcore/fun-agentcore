package com.funagent.dto.params.agentcore.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Map;
import lombok.Data;
import lombok.NoArgsConstructor;

/** FunAgent-owned mirror of AgentCore ListModelConnectionsRequest. */
@Data
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "AgentCore ListModelConnectionsParam contract owned by FunAgent")
public class ListModelConnectionsParam {

    private Boolean includeModels;
    private Integer maxResults;
    private String name;
    private String nextToken;
    private String protocol;
    private String providerType;
    private String searchType;

}
