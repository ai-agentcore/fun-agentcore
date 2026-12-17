package com.funagent.dto.params.agentcore.memory;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Map;
import lombok.Data;
import lombok.NoArgsConstructor;

/** FunAgent-owned mirror of AgentCore ListMemoriesRequest. */
@Data
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "AgentCore ListMemoriesParam contract owned by FunAgent")
public class ListMemoriesParam {

    private String agentId;
    private Integer maxResults;
    private String nextToken;
    private String sessionId;
    private String source;
    private String teamId;
    private String types;
    private String updatedAtFrom;
    private String updatedAtTo;
    private String userId;
    private Boolean valid;

}
