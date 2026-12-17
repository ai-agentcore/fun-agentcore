package com.funagent.dto.params.agentcore.skill;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Map;
import lombok.Data;
import lombok.NoArgsConstructor;

/** FunAgent-owned mirror of AgentCore PrecheckSkillUploadViaOssRequest.PrecheckSkillUploadViaOssRequestBody. */
@Data
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "AgentCore PrecheckSkillUploadViaOssParam contract owned by FunAgent")
public class PrecheckSkillUploadViaOssParam {

    private String ossObjectName;

}
