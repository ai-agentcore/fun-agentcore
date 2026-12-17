package com.funagent.dto.params.agentcore.mcpmarket;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Map;
import lombok.Data;
import lombok.NoArgsConstructor;

/** FunAgent-owned mirror of AgentCore ListMcpMarketItemsRequest. */
@Data
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "AgentCore ListMcpMarketItemsParam contract owned by FunAgent")
public class ListMcpMarketItemsParam {

    private String keyword;
    private Integer maxResults;
    private String mcpType;
    private String nextToken;
    private String officialTag;

}
