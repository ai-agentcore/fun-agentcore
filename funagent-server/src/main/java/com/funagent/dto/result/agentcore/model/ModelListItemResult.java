package com.funagent.dto.result.agentcore.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Map;
import lombok.Data;
import lombok.NoArgsConstructor;

/** FunAgent-owned mirror of AgentCore ListModelsResponseBody.ListModelsResponseBodyItems. */
@Data
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "AgentCore ModelListItemResult contract owned by FunAgent")
public class ModelListItemResult {

    private Capabilities capabilities;
    private String connectionId;
    private Long contextSize;
    private String createdAt;
    private String description;
    private Long maxTokens;
    private String modelId;
    private String modelName;
    private String updatedAt;
    private String workspaceId;

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class Capabilities {

        private Boolean audio;
        private Boolean document;
        private Boolean multiToolCall;
        private Boolean reasoning;
        private Boolean streamToolCall;
        private Boolean toolCall;
        private Boolean video;
        private Boolean vision;

    }

}
