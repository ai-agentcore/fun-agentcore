package com.funagent.dto.params.manageuser;

import io.swagger.v3.oas.annotations.media.Schema;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import lombok.Data;

@Data
@Schema(description = "批量创建单条：仅包含用户基础字段，不初始化 Workspace、资源授权或配额")
public class BatchCreateUserItemParam {

    @NotBlank
    @Size(max = 128)
    @Schema(description = "用户名")
    private String username;

    @NotBlank
    @Size(max = 256)
    @Schema(description = "邮箱（须包含 @）")
    private String email;

    @NotBlank
    @Schema(description = "用户组 ID（UUID）", requiredMode = Schema.RequiredMode.REQUIRED)
    private String userGroupId;

    @Size(max = 255)
    @Schema(description = "初始登录密码；不传时默认使用邮箱")
    private String initialPassword;
}
