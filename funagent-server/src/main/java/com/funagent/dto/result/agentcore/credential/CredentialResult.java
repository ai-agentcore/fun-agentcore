package com.funagent.dto.result.agentcore.credential;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Map;
import lombok.Data;
import lombok.NoArgsConstructor;

/** FunAgent-owned mirror of AgentCore GetCredentialResponseBody.GetCredentialResponseBodyData. */
@Data
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "AgentCore CredentialResult contract owned by FunAgent")
public class CredentialResult {

    private List<BoundAgents> boundAgents;
    private String createdAt;
    private String credentialId;
    private String credentialType;
    private String description;
    private String name;
    private String regionId;
    private List<ResourceRefs> resourceRefs;
    private String resourceScope;
    private String updatedAt;
    private String workspaceId;

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class BoundAgents {

        private String agentId;
        private String agentName;

    }

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class ResourceRefs {

        private String resourceId;
        private String resourceName;
        private String resourceType;

    }

}
