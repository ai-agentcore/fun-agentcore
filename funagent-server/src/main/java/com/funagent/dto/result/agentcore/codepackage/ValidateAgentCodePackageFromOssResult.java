package com.funagent.dto.result.agentcore.codepackage;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Map;
import lombok.Data;
import lombok.NoArgsConstructor;

/** FunAgent-owned mirror of AgentCore ValidateAgentCodePackageFromOssResponseBody.ValidateAgentCodePackageFromOssResponseBodyData. */
@Data
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "AgentCore ValidateAgentCodePackageFromOssResult contract owned by FunAgent")
public class ValidateAgentCodePackageFromOssResult {

    private String fileName;
    private Long fileSize;
    private String format;
    private String sourceUri;

}
