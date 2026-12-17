package com.funagent.dto.params.authconfig;

import io.swagger.v3.oas.annotations.media.Schema;
import javax.validation.constraints.NotNull;
import lombok.Data;

@Data
@Schema(description = "是否允许用户注册")
public class UpdateAllowRegistrationParam {

    @NotNull
    @Schema(description = "是否允许用户注册", required = true)
    private Boolean allowUserRegistration;
}
