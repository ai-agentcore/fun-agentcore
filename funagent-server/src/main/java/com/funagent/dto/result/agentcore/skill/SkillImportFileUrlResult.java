package com.funagent.dto.result.agentcore.skill;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Map;
import lombok.Data;
import lombok.NoArgsConstructor;

/** FunAgent-owned mirror of AgentCore GetSkillImportFileUrlResponseBody.GetSkillImportFileUrlResponseBodyData. */
@Data
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "AgentCore SkillImportFileUrlResult contract owned by FunAgent")
public class SkillImportFileUrlResult {

    private String contentType;
    private String maxSize;
    private String ossObjectName;
    private String uploadUrl;

}
