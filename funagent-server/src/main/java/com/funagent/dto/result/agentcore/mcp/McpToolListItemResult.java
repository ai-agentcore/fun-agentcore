package com.funagent.dto.result.agentcore.mcp;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Map;
import lombok.Data;
import lombok.NoArgsConstructor;

/** FunAgent-owned mirror of AgentCore ListMcpToolsResponseBody.ListMcpToolsResponseBodyItems. */
@Data
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "AgentCore McpToolListItemResult contract owned by FunAgent")
public class McpToolListItemResult {

    private String inputSchema;
    private String outputSchema;
    private String toolDescription;
    private String toolName;

}
