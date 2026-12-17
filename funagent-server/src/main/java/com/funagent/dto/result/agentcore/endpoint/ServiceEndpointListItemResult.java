package com.funagent.dto.result.agentcore.endpoint;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Map;
import lombok.Data;
import lombok.NoArgsConstructor;

/** FunAgent-owned mirror of AgentCore ListServiceEndpointsResponseBody.ListServiceEndpointsResponseBodyItems. */
@Data
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "AgentCore ServiceEndpointListItemResult contract owned by FunAgent")
public class ServiceEndpointListItemResult {

    private List<AccessUrls> accessUrls;
    private Authentication authentication;
    private String createdAt;
    private String endpointType;
    private String name;
    private String regionId;
    private String serviceEndpointId;
    private String status;
    private String statusReason;
    private Target target;
    private String updatedAt;
    private String workspaceId;

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class AccessUrls {

        private String accessType;
        private String status;
        private String statusReason;
        private String url;

    }

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class Authentication {

        private String type;

    }

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class Target {

        private String agentId;
        private String agentVersion;
        private String collaborationComponent;
        private String resourceBindingId;
        private String targetType;

    }

}
