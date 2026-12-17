package com.funagent.dto.params.admin;

import io.swagger.v3.oas.annotations.media.Schema;
import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.Size;
import lombok.Data;

@Data
@Schema(description = "更新 API Key")
public class UpdateApiKeyParam {

    @Size(max = 128)
    @Schema(description = "API Key 名称")
    private String name;

    @Min(value = 0, message = "status 仅支持 0（禁用）或 1（启用）")
    @Max(value = 1, message = "status 仅支持 0（禁用）或 1（启用）")
    @Schema(description = "状态：1=启用，0=禁用", allowableValues = {"0", "1"})
    private Integer status;
}
