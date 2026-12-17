package com.funagent.dto.params.agentcore.credential;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Map;
import lombok.Data;
import lombok.NoArgsConstructor;

/** FunAgent-owned mirror of AgentCore UpdateCredentialRequest.UpdateCredentialRequestBody. */
@Data
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "AgentCore UpdateCredentialParam contract owned by FunAgent")
public class UpdateCredentialParam {

    private String credentialMetadata;
    private String description;
    private List<ResourceRefs> resourceRefs;
    private String resourceScope;

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class ResourceRefs {

        private String resourceId;
        private String resourceName;
        private String resourceType;

    }

}
