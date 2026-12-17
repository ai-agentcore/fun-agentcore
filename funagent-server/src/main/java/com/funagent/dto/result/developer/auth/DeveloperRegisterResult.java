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
@Schema(description = "开发者注册结果")
public class DeveloperRegisterResult {

    @Schema(description = "用户 ID")
    private String userId;

    @Schema(description = "邮箱")
    private String email;
}
