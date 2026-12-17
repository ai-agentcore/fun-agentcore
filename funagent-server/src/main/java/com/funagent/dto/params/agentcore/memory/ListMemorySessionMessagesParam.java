package com.funagent.dto.params.agentcore.memory;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Map;
import lombok.Data;
import lombok.NoArgsConstructor;

/** FunAgent-owned mirror of AgentCore ListMemorySessionMessagesRequest. */
@Data
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "AgentCore ListMemorySessionMessagesParam contract owned by FunAgent")
public class ListMemorySessionMessagesParam {

    private String agentId;
    private Integer maxResults;
    private String nextToken;
    private String sessionId;
    private String userId;

}
