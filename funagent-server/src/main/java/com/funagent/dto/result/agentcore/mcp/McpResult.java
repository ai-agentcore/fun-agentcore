package com.funagent.dto.result.agentcore.mcp;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Map;
import lombok.Data;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** FunAgent-owned mirror of AgentCore GetMcpResponseBody.GetMcpResponseBodyData. */
@Data
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "AgentCore McpResult contract owned by FunAgent")
public class McpResult {

    private List<String> addresses;
    private Auth auth;
    private String createdAt;
    private List<String> customTags;
    private DeploymentConfig deploymentConfig;
    private String description;
    private String endpoint;
    private String functionName;
    private MarketSource marketSource;
    private String mcpServerConfig;
    private String mcpServerId;
    private String name;
    private String officialTag;
    private String permissionMode;
    private String protocol;
    private String status;
    private String statusReason;
    private String swaggerConfig;
    private Template template;
    private String type;
    private String updatedAt;
    private String url;
    private Boolean usageActive;

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class Auth {

        private AuthCodePackage codePackage;
        private AuthDirectProxy directProxy;
        private Boolean enabled;
        private List<AuthHttpToMcp> httpToMcp;

    }

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class AuthCodePackage {

        private String apiKey;
        private String headerName;

    }

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class AuthDirectProxy {

        private String name;

    }

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class AuthHttpToMcp {

        private String id;
        private String name;
        private String position;
        private String type;

    }

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class DeploymentConfig {

        private DeploymentConfigAccessControl accessControl;
        private DeploymentConfigAgentIdentityConfiguration agentIdentityConfiguration;
        private String artifactType;
        private DeploymentConfigCodeConfiguration codeConfiguration;
        private DeploymentConfigContainerConfiguration containerConfiguration;
        private DeploymentConfigHookConfiguration hookConfiguration;
        private DeploymentConfigLogConfiguration logConfiguration;
        private DeploymentConfigMcpConfiguration mcpConfiguration;
        private DeploymentConfigNasConfiguration nasConfiguration;
        private DeploymentConfigNetworkConfiguration networkConfiguration;
        private DeploymentConfigOssMountConfiguration ossMountConfiguration;
        private DeploymentConfigParameterTransformConfiguration parameterTransformConfiguration;
        private DeploymentConfigProxyConfiguration proxyConfiguration;
        private DeploymentConfigRuntimeConfiguration runtimeConfiguration;

    }

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class DeploymentConfigAccessControl {

        private String credentialId;
        private Boolean enabled;
        private String mode;

    }

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class DeploymentConfigAgentIdentityConfiguration {

        private Boolean authorizationEnabled;
        private String credentialProviderArn;
        private String credentialProviderType;
        private Boolean enabled;

    }

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class DeploymentConfigCodeConfiguration {

        private String codePackageToken;
        private List<String> command;
        private String language;

    }

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class DeploymentConfigContainerConfiguration {

        private String acrInstanceId;
        private List<String> command;
        private List<String> entrypoint;
        private String image;
        private String imageRegistryType;
        private String mcpRuntimeMode;
        private String sourceType;

    }

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class DeploymentConfigHookConfiguration {

        private List<DeploymentConfigHookConfigurationHooks> hooks;

    }

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class DeploymentConfigHookConfigurationHooks {

        private String apiVersion;
        private String description;
        private Boolean enabled;
        private String event;
        private Map<String, String> headers;
        private Integer timeout;
        private String url;

    }

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class DeploymentConfigLogConfiguration {

        private Boolean enableInstanceMetrics;
        private Boolean enableRequestMetrics;
        private String logBeginRule;
        private String logstore;
        private String project;

    }

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class DeploymentConfigMcpConfiguration {

        private String endpointPath;
        private Integer sessionConcurrencyPerInstance;
        private Integer sessionIdleTimeoutSeconds;
        private Integer sessionMaxLifetimeSeconds;

    }

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class DeploymentConfigNasConfiguration {

        private Integer groupId;
        private List<DeploymentConfigNasConfigurationMountPoints> mountPoints;
        private Integer userId;

    }

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class DeploymentConfigNasConfigurationMountPoints {

        private Boolean enableTls;
        private String mountDir;
        private String serverAddr;

    }

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class DeploymentConfigNetworkConfiguration {

        private String networkMode;
        private String securityGroupId;
        @Getter(onMethod_ = @JsonProperty("vSwitchIds"))
        @Setter(onMethod_ = @JsonProperty("vSwitchIds"))
        private List<String> vSwitchIds;
        private String vpcId;

    }

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class DeploymentConfigOssMountConfiguration {

        private List<DeploymentConfigOssMountConfigurationMountPoints> mountPoints;

    }

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class DeploymentConfigOssMountConfigurationMountPoints {

        private String bucketName;
        private String bucketPath;
        private String endpoint;
        private String mountDir;
        private Boolean readOnly;

    }

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class DeploymentConfigParameterTransformConfiguration {

        private Boolean enabled;
        private String ruleSetId;
        private String version;

    }

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class DeploymentConfigProxyConfiguration {

        private Boolean enabled;

    }

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class DeploymentConfigRuntimeConfiguration {

        private Double cpu;
        private Integer diskSize;
        private Map<String, String> environmentVariables;
        private String executionRoleArn;
        private Integer instanceConcurrency;
        private Integer memory;
        private Integer port;
        private Integer timeout;

    }

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class MarketSource {

        private String marketItemId;

    }

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class Template {

        private String appliedTemplateVersion;
        private String latestTemplateVersion;
        private String schemaVersion;
        private String templateInputSchema;
        private Boolean updateAvailable;

    }

}
