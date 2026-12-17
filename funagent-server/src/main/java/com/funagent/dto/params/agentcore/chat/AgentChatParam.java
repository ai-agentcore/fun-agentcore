package com.funagent.dto.params.agentcore.chat;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Map;
import javax.validation.Valid;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotEmpty;
import lombok.Data;

@Data
@Schema(description = "FunAgent AG-UI chat request")
public class AgentChatParam {

    @NotBlank
    private String agentId;

    @NotBlank
    private String runId;

    @NotEmpty
    @Valid
    private List<Message> messages;

    @Schema(description = "本次调用的提示词变量覆盖值，留空使用 Agent 默认值；透传至 AG-UI forwardedProps.system_prompt_vars")
    private Map<String, String> promptVariables;

    @Data
    public static class Message {

        @NotBlank
        private String role;

        @NotBlank
        private String content;

        private Long startTime;

        private Long endTime;
    }
}
