package com.funagent.dto.result.agentcore.skill;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Map;
import lombok.Data;
import lombok.NoArgsConstructor;

/** FunAgent-owned mirror of AgentCore PrecheckSkillUploadViaOssResponseBody.PrecheckSkillUploadViaOssResponseBodyData. */
@Data
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "AgentCore SkillUploadPrecheckResult contract owned by FunAgent")
public class SkillUploadPrecheckResult {

    private String draftMode;
    private String editingVersion;
    private String entryPath;
    private Boolean exists;
    private String headRevision;
    private String headStatus;
    private String maxPublishedVersion;
    private String owner;
    private String parsedVersion;
    private String precheckCode;
    private String reason;
    private String reviewingVersion;
    private String skillName;
    private String targetVersion;
    private String workspaceId;

}
