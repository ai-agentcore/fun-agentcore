package com.funagent.dto.result.agentcore.codepackage;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Map;
import lombok.Data;
import lombok.NoArgsConstructor;

/** FunAgent-owned mirror of AgentCore GetAgentCodePackageUploadUrlResponseBody.GetAgentCodePackageUploadUrlResponseBodyData. */
@Data
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "AgentCore AgentCodePackageUploadUrlResult contract owned by FunAgent")
public class AgentCodePackageUploadUrlResult {

    private String expiresAt;
    private Map<String, String> headers;
    private Long maxSize;
    private String sourceUri;
    private String uploadMethod;
    private String uploadUrl;

}
