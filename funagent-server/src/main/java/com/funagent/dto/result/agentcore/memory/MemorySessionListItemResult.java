package com.funagent.dto.result.agentcore.memory;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Map;
import lombok.Data;
import lombok.NoArgsConstructor;

/** FunAgent-owned mirror of AgentCore ListMemorySessionsResponseBody.ListMemorySessionsResponseBodyItems. */
@Data
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "AgentCore MemorySessionListItemResult contract owned by FunAgent")
public class MemorySessionListItemResult {

    private String agentId;
    private String createdAt;
    private Map<String, String> metadata;
    private String sessionId;
    private String teamId;
    private String title;
    private String userId;

}
