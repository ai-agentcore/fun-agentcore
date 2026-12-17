package com.funagent.dto.params.agentcore.skill;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Map;
import lombok.Data;
import lombok.NoArgsConstructor;

/** FunAgent-owned mirror of AgentCore UploadSkillViaOssRequest.UploadSkillViaOssRequestBody. */
@Data
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "AgentCore UploadSkillViaOssParam contract owned by FunAgent")
public class UploadSkillViaOssParam {

    private String commitMsg;
    private String ossObjectName;
    private Boolean overwrite;
    private String targetVersion;

}
