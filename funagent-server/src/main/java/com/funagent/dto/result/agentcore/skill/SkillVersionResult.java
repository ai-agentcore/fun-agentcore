package com.funagent.dto.result.agentcore.skill;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Map;
import lombok.Data;
import lombok.NoArgsConstructor;

/** FunAgent-owned mirror of AgentCore GetSkillVersionDetailResponseBody.GetSkillVersionDetailResponseBodyData. */
@Data
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "AgentCore SkillVersionResult contract owned by FunAgent")
public class SkillVersionResult {

    private String description;
    private String name;
    private Map<String, DataResourceValue> resource;
    private String skillMd;
    private String workspaceId;

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class DataResourceValue {

        private String content;
        private Map<String, Object> metadata;
        private String name;
        private String type;

    }

}
