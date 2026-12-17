package com.funagent.dto.result.agentcore.memory;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Map;
import lombok.Data;
import lombok.NoArgsConstructor;

/** FunAgent-owned mirror of AgentCore SearchMemoriesResponseBody.SearchMemoriesResponseBodyData. */
@Data
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "AgentCore SearchMemoriesResult contract owned by FunAgent")
public class SearchMemoriesResult {

    private List<Memories> memories;

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class Memories {

        private MemoriesMemory memory;
        private Float score;
        private Float similarity;

    }

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class MemoriesMemory {

        private MemoriesMemoryContent content;
        private String createdAt;
        private String memoryId;
        private Map<String, String> metadata;
        private MemoriesMemoryScope scope;
        private String source;
        private String type;
        private String updatedAt;
        private Boolean valid;

    }

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class MemoriesMemoryContent {

        private String text;

    }

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class MemoriesMemoryScope {

        private String agentId;
        private String sessionId;
        private String teamId;
        private String userId;

    }

}
