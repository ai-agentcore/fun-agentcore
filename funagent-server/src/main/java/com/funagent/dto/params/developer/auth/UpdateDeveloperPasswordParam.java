package com.funagent.dto.params.developer.auth;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Size;
import lombok.Data;

/**
 * 开发者修改密码请求体，仅新密码（不校验旧密码，参考 funagent-admin UpdateAdminPasswordPayload）。
 */
@Data
public class UpdateDeveloperPasswordParam {

    @NotBlank(message = "新密码不能为空")
    @Size(min = 8, message = "密码长度至少8位")
    @Pattern(
            regexp = "^(?=.*[a-zA-Z])(?=.*\\d)(?=.*[!@#$%^&*()_+\\-=\\[\\]{};':\"\\\\|,.<>/?]).{8,}$",
            message = "密码须包含字母、数字和特殊字符")
    private String newPassword;
}
