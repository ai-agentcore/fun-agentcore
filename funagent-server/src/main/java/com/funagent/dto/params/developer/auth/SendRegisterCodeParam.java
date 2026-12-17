package com.funagent.dto.params.developer.auth;

import io.swagger.v3.oas.annotations.media.Schema;
import javax.validation.constraints.Email;
import javax.validation.constraints.NotBlank;
import lombok.Data;

@Data
@Schema(description = "发送注册验证码：邮箱必填，验证码将发送到该邮箱")
public class SendRegisterCodeParam {

    @NotBlank
    @Email
    @Schema(description = "邮箱", requiredMode = Schema.RequiredMode.REQUIRED)
    private String email;
}
