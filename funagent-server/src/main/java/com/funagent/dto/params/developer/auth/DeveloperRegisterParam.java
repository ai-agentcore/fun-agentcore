package com.funagent.dto.params.developer.auth;

import io.swagger.v3.oas.annotations.media.Schema;
import javax.validation.constraints.Email;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;
import lombok.Data;

@Data
@Schema(description = "开发者注册：姓名、邮箱、密码、验证码；用户组可选，不传则使用默认用户组")
public class DeveloperRegisterParam {

    @NotBlank
    @Size(max = 128)
    @Schema(description = "姓名")
    private String name;

    @NotBlank
    @Email
    @Schema(description = "邮箱")
    private String email;

    @NotBlank
    @Size(min = 6, max = 64)
    @Schema(description = "密码")
    private String password;

    @NotBlank
    @Schema(description = "验证码（从发送验证码接口获取后填写）", requiredMode = Schema.RequiredMode.REQUIRED)
    private String verificationCode;

    @Schema(description = "用户组 ID（UUID），不传则使用默认用户组")
    private String userGroupId;
}
