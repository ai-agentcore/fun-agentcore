package com.funagent.dto.params.developer.auth;

import io.swagger.v3.oas.annotations.media.Schema;
import javax.validation.constraints.NotBlank;
import lombok.Data;

@Data
@Schema(description = "开发者 SSO 登录")
public class DeveloperSsoLoginParam {

    @NotBlank
    @Schema(description = "SSO IdP 返回的 id_token 或 access_token，用于校验并关联/创建开发者用户")
    private String idToken;
}
