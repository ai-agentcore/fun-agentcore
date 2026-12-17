package com.funagent.dto.params.agentcore.skill;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Map;
import lombok.Data;
import lombok.NoArgsConstructor;

/** FunAgent-owned mirror of AgentCore CreateSkillDraftRequest.CreateSkillDraftRequestBody. */
@Data
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "AgentCore CreateSkillDraftParam contract owned by FunAgent")
public class CreateSkillDraftParam {

    private String basedOnVersion;
    private String commitMsg;
    private String skillCard;
    private String skillName;
    private String targetVersion;

}
