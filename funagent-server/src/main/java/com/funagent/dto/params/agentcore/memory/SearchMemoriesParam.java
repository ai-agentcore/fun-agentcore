package com.funagent.dto.params.agentcore.memory;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Map;
import lombok.Data;
import lombok.NoArgsConstructor;

/** FunAgent-owned mirror of AgentCore SearchMemoriesRequest.SearchMemoriesRequestBody. */
@Data
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "AgentCore SearchMemoriesParam contract owned by FunAgent")
public class SearchMemoriesParam {

    private Boolean enableRerank;
    private Map<String, String> metadata;
    private Float minScore;
    private Float minSimilarity;
    private String query;
    private Scope scope;
    private Integer topK;
    private List<String> types;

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
