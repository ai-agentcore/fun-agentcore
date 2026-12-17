package com.funagent.dto.result.agentcore.memory;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Map;
import lombok.Data;
import lombok.NoArgsConstructor;

/** FunAgent-owned mirror of AgentCore GetMemoryTaskResponseBody.GetMemoryTaskResponseBodyData. */
@Data
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "AgentCore MemoryTaskResult contract owned by FunAgent")
public class MemoryTaskResult {

    private List<Changes> changes;
    private String createdAt;
    private Error error;
    private String finishedAt;
    private Input input;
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
    public static class Input {

        private List<InputEvents> events;
        private List<InputMessages> messages;
        private Map<String, String> metadata;
        private String referenceTime;
        private String text;
        private String type;

    }

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class InputEvents {

        private InputEventsData data;
        private String eventId;
        private Long timestamp;
        private String type;

    }

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class InputEventsData {

        private String callId;
        private List<InputEventsDataContent> content;
        private List<String> eventIds;
        private String parentEventId;
        private InputEventsDataParentScope parentScope;
        private String role;
        private String summary;

    }

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class InputEventsDataContent {

        private Object arguments;
        private String callId;
        private String format;
        private String name;
        private String text;
        private String type;
        private Object value;

    }

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class InputEventsDataParentScope {

        private String agentId;
        private String sessionId;
        private String teamId;
        private String userId;

    }

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class InputMessages {

        private String content;
        private String referenceTime;
        private String role;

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
