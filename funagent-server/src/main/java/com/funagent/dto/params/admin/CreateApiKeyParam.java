package com.funagent.dto.params.admin;

import io.swagger.v3.oas.annotations.media.Schema;
import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;
import lombok.Data;

@Data
@Schema(description = "创建 API Key")
public class CreateApiKeyParam {

    @NotBlank
    @Size(max = 128)
    @Schema(description = "API Key 名称，用于标识用途", example = "CI/CD 自动化")
    private String name;

    @Min(value = 0, message = "expireDays 不能为负数")
    @Max(value = 3650, message = "expireDays 最多 3650 天（10 年）")
    @Schema(description = "过期时间（天数），为空或 0 表示永不过期；最大 3650", example = "90")
    private Integer expireDays;
}
