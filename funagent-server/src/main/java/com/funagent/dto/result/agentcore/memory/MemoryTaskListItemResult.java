package com.funagent.dto.result.agentcore.memory;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Map;
import lombok.Data;
import lombok.NoArgsConstructor;

/** FunAgent-owned mirror of AgentCore ListMemoryTasksResponseBody.ListMemoryTasksResponseBodyItems. */
@Data
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "AgentCore MemoryTaskListItemResult contract owned by FunAgent")
public class MemoryTaskListItemResult {

    private List<Changes> changes;
    private String createdAt;
    private Error error;
    private String finishedAt;
    private Long inputMessageCount;
    private Long inputTokenCount;
    private List<Memories> memories;
    private String startedAt;
    private String status;
    private StrategyConfig strategyConfig;
    private String taskId;
    private String triggerType;

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class Changes {

        private String memoryId;
        private String operation;

    }

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class Error {

        private String code;
        private String message;

    }

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class Memories {

        private String memoryId;

    }

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class StrategyConfig {

        private String instruction;
        private String type;

    }

}
