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
@Schema(description = "交换机项")
public class VSwitchItemResult {

    @Schema(description = "交换机 ID")
    private String vswitchId;

    @Schema(description = "交换机名称")
    private String vswitchName;

    @Schema(description = "CIDR 块")
    private String cidrBlock;

    @Schema(description = "可用区 ID")
    private String zoneId;

    @Schema(description = "所属 VPC ID")
    private String vpcId;

    @Schema(description = "状态")
    private String status;

    @Schema(description = "可用 IP 数")
    private Long availableIpAddressCount;
}
