package com.funagent.dto.result.agentcore.agent;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Map;
import lombok.Data;
import lombok.NoArgsConstructor;

/** FunAgent-owned mirror of AgentCore CreateManagedAgentResponseBody.CreateManagedAgentResponseBodyData. */
@Data
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "AgentCore CreateManagedAgentResult contract owned by FunAgent")
public class CreateManagedAgentResult {

    private String accessMode;
    private String accessScope;
    private String agentId;
    private List<AgenticFsMounts> agenticFsMounts;
    private List<ConfiguredSkills> configuredSkills;
    private String createMode;
    private String createdAt;
    private String deployType;
    private String description;
    private Environment environment;
    private Harness harness;
    private String instruction;
    private Long latestSpecVersion;
    private String latestVersionStatus;
    private Model model;
    private String name;
    private Network network;
    private List<OssMounts> ossMounts;
    private List<PromptVariables> promptVariables;
    private String regionId;
    private Runtime runtime;
    private Map<String, Long> sandboxPhaseCounts;
    private List<Skills> skills;
    private String status;
    private List<SubAgents> subAgents;
    private Template template;
    private List<Tools> tools;
    private String updatedAt;
    private String workspaceId;

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class AgenticFsMounts {

        private String mountPath;
        private String path;
        private Boolean readOnly;
        private String server;

    }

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
    public static class Environment {

        private List<EnvironmentCredentialReferences> credentialReferences;
        private List<EnvironmentVariables> variables;

    }

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class EnvironmentCredentialReferences {

        private String credentialId;

    }

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class EnvironmentVariables {

        private String name;
        private String value;

    }

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class Harness {

        private HarnessConfiguration configuration;
        private String type;

    }

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class HarnessConfiguration {

        private String connectorServiceAccountKey;
        private String connectorServiceAccountName;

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
    public static class Network {

        private NetworkAccessInternet accessInternet;
        private NetworkAccessVpc accessVpc;

    }

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class NetworkAccessInternet {

        private Boolean enabled;

    }

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class NetworkAccessVpc {

        private Boolean enabled;

    }

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class OssMounts {

        private String bucketName;
        private String mountPath;
        private String path;
        private Boolean readOnly;

    }

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class PromptVariables {

        private String defaultValue;
        private String description;
        private String name;

    }

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class Runtime {

        private RuntimeCompute compute;
        private RuntimeHpa hpa;
        private RuntimeSessionPolicy sessionPolicy;

    }

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class RuntimeCompute {

        private String computeClass;

    }

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class RuntimeHpa {

        private Boolean enabled;
        private Integer maxConcurrentSessionsPerSandbox;
        private Integer maxSandboxCount;
        private Integer minSandboxCount;
        private Integer sessionTtlSeconds;

    }

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class RuntimeSessionPolicy {

        private String headerName;
        private String type;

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
    public static class SubAgents {

        private String instruction;
        private String name;
        private List<SubAgentsSkills> skills;

    }

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class SubAgentsSkills {

        private String name;
        private String version;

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
