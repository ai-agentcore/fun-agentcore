package com.funagent.dto.result.agentcore.skill;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Map;
import lombok.Data;
import lombok.NoArgsConstructor;

/** FunAgent-owned mirror of AgentCore ListSkillsResponseBody.ListSkillsResponseBodyData. */
@Data
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "AgentCore SkillPageResult contract owned by FunAgent")
public class SkillPageResult {

    private List<PageItems> pageItems;
    private Integer pageNumber;
    private Integer pagesAvailable;
    private Integer totalCount;

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class PageItems {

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
        private String workspaceId;
        private Boolean writeable;

    }

}
