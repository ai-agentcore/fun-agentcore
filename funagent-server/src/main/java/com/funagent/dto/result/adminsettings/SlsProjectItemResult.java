package com.funagent.dto.result.adminsettings;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "SLS 日志项目")
public class SlsProjectItemResult {

    @Schema(description = "项目名称")
    private String projectName;

    @Schema(description = "项目描述")
    private String description;

    @Schema(description = "所在地域")
    private String region;
}
