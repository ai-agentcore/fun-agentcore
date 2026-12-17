package com.funagent.dto.result.agentcore.memory;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Map;
import lombok.Data;
import lombok.NoArgsConstructor;

/** FunAgent-owned mirror of AgentCore ListMemoriesResponseBody.ListMemoriesResponseBodyItems. */
@Data
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "AgentCore MemoryListItemResult contract owned by FunAgent")
public class MemoryListItemResult {

    private Content content;
    private String createdAt;
    private String memoryId;
    private Map<String, String> metadata;
    private Scope scope;
    private String source;
    private String type;
    private String updatedAt;
    private Boolean valid;

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class Content {

        private String text;

    }

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class Scope {

        private String agentId;
        private String sessionId;
        private String teamId;
        private String userId;

    }

}
