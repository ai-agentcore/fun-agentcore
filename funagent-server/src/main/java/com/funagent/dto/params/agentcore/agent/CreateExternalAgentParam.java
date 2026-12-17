package com.funagent.dto.params.agentcore.agent;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Map;
import lombok.Data;
import lombok.NoArgsConstructor;

/** FunAgent-owned mirror of AgentCore CreateExternalAgentRequest.CreateExternalAgentRequestBody. */
@Data
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "AgentCore CreateExternalAgentParam contract owned by FunAgent")
public class CreateExternalAgentParam {

    private String description;
    private String instruction;
    private Model model;
    private String modelSource;
    private String name;
    private List<Skills> skills;
    private Template template;
    private List<Tools> tools;

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class Model {

        private String modelConnectionId;
        private String modelName;
        private ModelQuota quota;

    }

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class ModelQuota {

        private Boolean enabled;
        private String limitType;
        private String periodType;
        private Long usageLimit;

    }

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class Skills {

        private String name;
        private String sourceType;
        private String version;
        private SkillsVersionSelector versionSelector;

    }

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class SkillsVersionSelector {

        private String type;
        private String value;

    }

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class Template {

        private TemplateAiRegistry aiRegistry;

    }

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class TemplateAiRegistry {

        private String name;
        private String version;

    }

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class Tools {

        private String name;
        private String type;

    }

}
