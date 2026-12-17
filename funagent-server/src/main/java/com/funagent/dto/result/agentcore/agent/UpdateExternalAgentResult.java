package com.funagent.dto.result.agentcore.agent;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Map;
import lombok.Data;
import lombok.NoArgsConstructor;

/** FunAgent-owned mirror of AgentCore UpdateExternalAgentResponseBody.UpdateExternalAgentResponseBodyData. */
@Data
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "AgentCore UpdateExternalAgentResult contract owned by FunAgent")
public class UpdateExternalAgentResult {

    private String agentId;
    private List<ConfiguredSkills> configuredSkills;
    private String createMode;
    private String createdAt;
    private String deployType;
    private String description;
    private ExternalAgentStatus externalAgentStatus;
    private String instruction;
    private Long latestSpecVersion;
    private String latestVersionStatus;
    private Model model;
    private String modelSource;
    private String name;
    private String regionId;
    private String runtime;
    private List<Skills> skills;
    private String status;
    private Template template;
    private List<Tools> tools;
    private String updatedAt;
    private String workspaceId;

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class ConfiguredSkills {

        private String name;
        private String sourceType;
        private String version;
        private ConfiguredSkillsVersionSelector versionSelector;

    }

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class ConfiguredSkillsVersionSelector {

        private String type;
        private String value;

    }

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class ExternalAgentStatus {

        private String heartbeatStatus;
        private String lastActiveAt;
        private String lastHeartbeat;
        private String localIP;
        private String runtime;

    }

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
        private Boolean overLimit;
        private String periodType;
        private String ruleStatus;
        private Long usageLimit;
        private Long usedAmount;

    }

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class Skills {

        private String appliedVersion;
        private Boolean fromTemplate;
        private String name;
        private String resolvedVersion;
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
