package com.funagent.dto.params.agentcore.codepackage;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Map;
import lombok.Data;
import lombok.NoArgsConstructor;

/** FunAgent-owned mirror of AgentCore ValidateAgentCodePackageFromOssRequest.ValidateAgentCodePackageFromOssRequestBody. */
@Data
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "AgentCore ValidateAgentCodePackageFromOssParam contract owned by FunAgent")
public class ValidateAgentCodePackageFromOssParam {

    private String ossBucketName;
    private String ossObjectName;

}
