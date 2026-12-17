package com.funagent.dto.params.agentcore.access;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.ArrayList;
import java.util.List;
import javax.validation.Valid;
import javax.validation.constraints.NotBlank;
import lombok.Data;

@Data
@Schema(description = "全量更新 Workspace 直接授权；不在列表中的直接授权将被移除")
public class UpdateWorkspaceGrantsParam {

    @Valid
    private List<WorkspaceItem> workspaces = new ArrayList<>();

    @Data
    public static class WorkspaceItem {
        @NotBlank
        private String workspaceId;

        @Schema(description = "可选的工作空间展示名称；新增授权省略或留空时以 workspaceId 保存，已有授权省略或留空时保留原名称")
        private String workspaceName;

        @NotBlank
        @Schema(description = "ALL 或 SELECTED")
        private String accessMode;
    }
}
