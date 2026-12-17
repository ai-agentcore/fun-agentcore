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
@Schema(description = "安全组项")
public class SecurityGroupItemResult {

    @Schema(description = "安全组 ID")
    private String securityGroupId;

    @Schema(description = "安全组名称")
    private String securityGroupName;

    @Schema(description = "安全组描述")
    private String description;

    @Schema(description = "所属 VPC ID")
    private String vpcId;

    @Schema(description = "安全组类型：normal / enterprise")
    private String securityGroupType;

    @Schema(description = "是否系统托管")
    private Boolean serviceManaged;
}
