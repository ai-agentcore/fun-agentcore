package com.funagent.dto.params.agentcore.skill;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Map;
import lombok.Data;
import lombok.NoArgsConstructor;

/** FunAgent-owned mirror of AgentCore ListSkillsRequest. */
@Data
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "AgentCore ListSkillsParam contract owned by FunAgent")
public class ListSkillsParam {

    private String orderBy;
    private String owner;
    private Integer pageNo;
    private Integer pageSize;
    private String scope;
    private String search;
    private String skillName;

}
