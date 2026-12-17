package com.funagent.dto.params.agentcore.memory;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Map;
import lombok.Data;
import lombok.NoArgsConstructor;

/** FunAgent-owned mirror of AgentCore AddMemoriesRequest.AddMemoriesRequestBody. */
@Data
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "AgentCore AddMemoriesParam contract owned by FunAgent")
public class AddMemoriesParam {

    private Boolean extract;
    private List<Memories> memories;
    private List<Messages> messages;
    private Map<String, String> metadata;
    private String referenceTime;
    private Scope scope;
    private Boolean sync;
    private String text;

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class Memories {

        private Map<String, String> metadata;
        private String text;
        private String type;

    }

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class Messages {

        private String content;
        private String referenceTime;
        private String role;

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
