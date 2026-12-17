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
@Schema(description = "VPC 项")
public class VpcItemResult {

    @Schema(description = "VPC ID")
    private String vpcId;

    @Schema(description = "VPC 名称")
    private String vpcName;

    @Schema(description = "VPC CIDR 块")
    private String cidrBlock;

    @Schema(description = "VPC 状态")
    private String status;
}
