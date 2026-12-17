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
@Schema(description = "VPC 公网出口检查结果")
public class PublicNatCheckResult {

    @Schema(description = "该 VPC 下是否已存在可用的公网 NAT 网关")
    private Boolean hasPublicNat;
}
