package com.funagent.dto.result.developer.acr;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "ACR 企业版实例项")
public class AcrInstanceResult {

    @Schema(description = "实例 ID")
    private String instanceId;

    @Schema(description = "实例名称")
    private String instanceName;

    @Schema(description = "实例状态")
    private String instanceStatus;
}
