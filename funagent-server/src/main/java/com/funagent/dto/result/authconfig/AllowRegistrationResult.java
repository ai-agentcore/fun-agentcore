package com.funagent.dto.result.authconfig;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "是否允许用户注册")
public class AllowRegistrationResult {

    @Schema(description = "是否允许用户注册")
    private Boolean allowUserRegistration;
}
