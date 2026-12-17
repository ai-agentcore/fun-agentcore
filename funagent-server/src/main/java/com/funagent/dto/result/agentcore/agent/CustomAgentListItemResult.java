package com.funagent.dto.result.agentcore.agent;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Map;
import lombok.Data;
import lombok.NoArgsConstructor;

/** FunAgent-owned mirror of AgentCore ListCustomAgentsResponseBody.ListCustomAgentsResponseBodyItems. */
@Data
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "AgentCore CustomAgentListItemResult contract owned by FunAgent")
public class CustomAgentListItemResult {

    private String accessMode;
    private String accessScope;
    private String agentId;
    private Artifact artifact;
    private CodePackageInfo codePackageInfo;
    private String createMode;
    private String createdAt;
    private String deployType;
    private String description;
    private Long latestSpecVersion;
    private String name;
    private List<Protocol> protocol;
    private String runtime;
    private String status;
    private String updatedAt;
    private String workspaceId;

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
    public static class CodePackageInfo {

        private String crc64;
        private String etag;
        private String fileName;
        private Long fileSize;
        private String format;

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

}
