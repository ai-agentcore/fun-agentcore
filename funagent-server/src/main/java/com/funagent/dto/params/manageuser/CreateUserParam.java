package com.funagent.dto.params.manageuser;

import com.funagent.dto.params.agentcore.access.UpdateResourceGrantsParam;
import com.funagent.dto.params.agentcore.access.UpdateWorkspaceGrantsParam;
import com.funagent.dto.params.agentcore.access.WorkspaceQuotaOverridesParam;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import javax.validation.Valid;
import javax.validation.constraints.Email;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;
import lombok.Data;

@Data
@Schema(description = "创建用户，并可在同一本地事务中初始化 Workspace、资源授权和配额")
public class CreateUserParam {

    @NotBlank
    @Size(max = 128)
    @Schema(description = "用户名")
    private String username;

    @NotBlank
    @Email
    @Schema(description = "邮箱")
    private String email;

    @NotBlank
    @Schema(description = "用户组 ID（UUID）", requiredMode = Schema.RequiredMode.REQUIRED)
    private String userGroupId;

    @Size(max = 255)
    @Schema(description = "初始登陆密码，不传则不设置；默认可与邮箱一致")
    private String initialPassword;

    @Valid
    private List<UpdateWorkspaceGrantsParam.WorkspaceItem> workspaces;

    @Valid
    private List<UpdateResourceGrantsParam> resources;

    @Valid
    private List<WorkspaceQuotaOverridesParam> quotas;
}
