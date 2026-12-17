package com.funagent.dto.params.usergroup;

import com.funagent.dto.params.agentcore.access.UpdateResourceGrantsParam;
import com.funagent.dto.params.agentcore.access.UpdateWorkspaceGrantsParam;
import com.funagent.dto.params.agentcore.access.WorkspaceQuotaOverridesParam;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import javax.validation.Valid;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;
import lombok.Data;

@Data
@Schema(description = "创建用户组，并可在同一本地事务中初始化 Workspace、资源授权和配额")
public class CreateUserGroupParam {

    @NotBlank(message = "用户组名称不能为空")
    @Size(max = 128)
    private String name;

    @Size(max = 512)
    private String description;

    @Valid
    private List<UpdateWorkspaceGrantsParam.WorkspaceItem> workspaces;

    @Valid
    private List<UpdateResourceGrantsParam> resources;

    @Valid
    private List<WorkspaceQuotaOverridesParam> quotas;
}
