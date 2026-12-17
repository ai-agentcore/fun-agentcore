package com.funagent.dto.result.agentcore.skill;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Schema(description = "FunAgent Skill 代码包上传及预检结果；尚未导入或覆盖草稿")
public class SkillFileUploadResult {
    private String ossObjectName;
    private List<SkillUploadPrecheckResult> items;
}
