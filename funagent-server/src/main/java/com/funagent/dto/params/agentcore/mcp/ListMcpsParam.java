package com.funagent.dto.params.agentcore.mcp;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Map;
import lombok.Data;
import lombok.NoArgsConstructor;

/** FunAgent-owned mirror of AgentCore ListMcpsRequest. */
@Data
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "AgentCore ListMcpsParam contract owned by FunAgent")
public class ListMcpsParam {

    private String customTag;
    private Integer maxResults;
    private String name;
    private String nextToken;
    private String officialTag;
    private String searchType;
    private Boolean usageActive;

}
