package com.funagent.dto.params.developer.auth;

import io.swagger.v3.oas.annotations.media.Schema;
import javax.validation.constraints.Email;
import javax.validation.constraints.NotBlank;
import lombok.Data;

@Data
@Schema(description = "开发者邮箱+密码登录")
public class DeveloperLoginParam {

    @NotBlank
    @Email
    @Schema(description = "邮箱")
    private String email;

    @NotBlank
    @Schema(description = "密码")
    private String password;
}
