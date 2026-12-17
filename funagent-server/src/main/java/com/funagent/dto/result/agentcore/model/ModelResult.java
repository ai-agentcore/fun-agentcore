package com.funagent.dto.result.agentcore.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Map;
import lombok.Data;
import lombok.NoArgsConstructor;

/** FunAgent-owned mirror of AgentCore GetModelResponseBody.GetModelResponseBodyData. */
@Data
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "AgentCore ModelResult contract owned by FunAgent")
public class ModelResult {

    private Capabilities capabilities;
    private String connectionId;
    private Long contextSize;
    private String createdAt;
    private String description;
    private Long maxTokens;
    private String modelId;
    private String modelName;
    private String regionId;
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
