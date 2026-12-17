package com.funagent.dto.result.common;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
@Schema(description = "登录凭证")
public class AuthResult {

    @JsonProperty("access_token")
    @Schema(description = "访问令牌", example = "eyJ0eXAiOiJKV1QiLCJhbGciOiJIUzI1NiJ9...")
    private String accessToken;

    @JsonProperty("token_type")
    @Builder.Default
    @Schema(description = "令牌类型", example = "Bearer")
    private String tokenType = "Bearer";

    @JsonProperty("expires_in")
    @Schema(description = "过期时间（秒）", example = "86400")
    private Long expiresIn;

    public static AuthResult of(String accessToken, Long expiresIn) {
        return AuthResult.builder().accessToken(accessToken).expiresIn(expiresIn).build();
    }
}
