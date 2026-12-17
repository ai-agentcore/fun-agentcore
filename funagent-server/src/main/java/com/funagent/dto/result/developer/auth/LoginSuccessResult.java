package com.funagent.dto.result.developer.auth;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "登录成功返回 data 结构")
public class LoginSuccessResult {

    @Schema(description = "成功提示", example = "login success")
    private String message;
}
