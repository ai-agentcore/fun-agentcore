package com.funagent.dto.result.agentcore.skill;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Map;
import lombok.Data;
import lombok.NoArgsConstructor;

/** FunAgent-owned mirror of AgentCore GetSkillDetailResponseBody.GetSkillDetailResponseBodyData. */
@Data
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "AgentCore SkillResult contract owned by FunAgent")
public class SkillResult {

    private String bizTags;
    private String description;
    private Long downloadCount;
    private String draftMode;
    private String editingVersion;
    private Boolean enable;
    private String from;
    private Map<String, String> labels;
    private String name;
    private Integer onlineCnt;
    private String owner;
    private String reviewingVersion;
    private String scope;
    private Long updateTime;
    private List<Versions> versions;
    private String workspaceId;
    private Boolean writeable;

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class Versions {

        private String author;
        private String commitMsg;
        private String contentMd5;
        private Long createTime;
        private String description;
        private Long downloadCount;
        private String publishPipelineInfo;
        private String status;
        private Long updateTime;
        private String version;

    }

}
