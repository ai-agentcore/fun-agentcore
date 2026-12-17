package com.funagent.dto.params.agentcore.workspace;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Map;
import lombok.Data;
import lombok.NoArgsConstructor;

/** FunAgent-owned mirror of AgentCore ListWorkspacesRequest. */
@Data
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "AgentCore ListWorkspacesParam contract owned by FunAgent")
public class ListWorkspacesParam {

    private Integer maxResults;
    private String nextToken;
    private Integer skip;

}
