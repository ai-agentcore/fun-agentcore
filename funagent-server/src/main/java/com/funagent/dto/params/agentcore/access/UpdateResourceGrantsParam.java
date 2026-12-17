package com.funagent.dto.params.agentcore.access;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.ArrayList;
import java.util.List;
import javax.validation.Valid;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import lombok.Data;

@Data
@Schema(description = "全量更新指定 Workspace 下的直接 SELECTED 资源授权")
public class UpdateResourceGrantsParam {

    @NotBlank
    private String workspaceId;

    @Valid
    @NotNull
    private SelectedWorkspaceResources selectedResources;

    @Valid
    @Schema(description = "所选资源的 ID/名称元数据；已有授权可省略，新授权必须提供")
    private List<SelectedResourceDetail> resourceDetails = new ArrayList<>();
}
