package com.funagent.dto.result.agentcore.workspace;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Map;
import lombok.Data;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** FunAgent-owned mirror of AgentCore GetWorkspaceResponseBody.GetWorkspaceResponseBodyData. */
@Data
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "AgentCore WorkspaceResult contract owned by FunAgent")
public class WorkspaceResult {

    private String authorizationStatus;
    private String bucketName;
    private String createTime;
    private String name;
    private NetworkConfiguration networkConfiguration;
    private String regionId;
    private String status;
    private String statusReason;
    private String storageType;
    private String tenantId;
    private String workspaceId;

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class NetworkConfiguration {

        private Boolean privateIngressEnabled;
        private Boolean publicEgressEnabled;
        private String publicEgressIp;
        private Boolean publicIngressEnabled;
        private NetworkConfigurationVpc vpc;

    }

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class NetworkConfigurationVpc {

        private Boolean enabled;
        @Getter(onMethod_ = @JsonProperty("vSwitchIds"))
        @Setter(onMethod_ = @JsonProperty("vSwitchIds"))
        private List<String> vSwitchIds;
        private String vpcId;

    }

}
