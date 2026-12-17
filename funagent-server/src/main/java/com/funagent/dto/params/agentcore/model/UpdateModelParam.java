package com.funagent.dto.params.agentcore.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Map;
import lombok.Data;
import lombok.NoArgsConstructor;

/** FunAgent-owned mirror of AgentCore UpdateModelRequest.UpdateModelRequestBody. */
@Data
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "AgentCore UpdateModelParam contract owned by FunAgent")
public class UpdateModelParam {

    private Capabilities capabilities;
    private Long contextSize;
    private String description;
    private Long maxTokens;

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
