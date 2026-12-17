package com.funagent.dto.params.agentcore.agent;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Map;
import lombok.Data;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** FunAgent-owned mirror of AgentCore CreateCustomAgentRequest.CreateCustomAgentRequestBody. */
@Data
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "AgentCore CreateCustomAgentParam contract owned by FunAgent")
public class CreateCustomAgentParam {

    private String accessMode;
    private String accessScope;
    private List<AgenticFsMounts> agenticFsMounts;
    private Artifact artifact;
    private CustomImage customImage;
    private String description;
    private Environment environment;
    private HealthCheck healthCheck;
    private Logging logging;
    private String name;
    private Network network;
    private Observability observability;
    private List<OssMounts> ossMounts;
    private List<Protocol> protocol;
    private String roleArn;
    private Runtime runtime;
    private Boolean useImageCache;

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
    public static class Artifact {

        private ArtifactCode code;
        private ArtifactContainer container;
        private Integer port;

    }

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class ArtifactCode {

        private String entrypoint;
        private String languageRuntime;
        private String sourceUri;

    }

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class ArtifactContainer {

        private String entrypoint;
        private String instanceId;
        private String namespace;
        private String repo;
        private String tag;
        private String type;

    }

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class CustomImage {

        private String image;
        private String password;
        private CustomImagePullNetwork pullNetwork;
        private Boolean skipTlsVerify;
        private String username;

    }

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class CustomImagePullNetwork {

        private String securityGroupId;
        private String type;
        @Getter(onMethod_ = @JsonProperty("vSwitchId"))
        @Setter(onMethod_ = @JsonProperty("vSwitchId"))
        private String vSwitchId;
        private String vpcId;

    }

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class Environment {

        private List<EnvironmentVariables> variables;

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
    public static class HealthCheck {

        private Integer healthyThreshold;
        private Integer intervalSeconds;
        private String path;
        private Integer port;
        private Integer timeoutSeconds;
        private Integer unhealthyThreshold;

    }

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class Logging {

        private LoggingSls sls;

    }

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class LoggingSls {

        private String logstore;
        private String project;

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
    public static class Observability {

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
    public static class Protocol {

        private Map<String, String> headers;
        private List<ProtocolPaths> paths;
        private String type;

    }

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class ProtocolPaths {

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

}
