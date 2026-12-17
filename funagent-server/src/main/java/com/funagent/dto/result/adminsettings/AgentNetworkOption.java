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
@Schema(description = "AgentCore Agent 网络访问预配置")
public class AgentNetworkOption {

    @Schema(description = "预配置 ID")
    private String id;

    @Schema(description = "预配置名称")
    private String name;

    @Schema(description = "是否允许访问公网")
    private Boolean accessInternet;

    @Schema(description = "是否允许访问当前工作空间 VPC")
    private Boolean accessVpc;
}
