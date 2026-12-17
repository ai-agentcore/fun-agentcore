package com.funagent.dto.result.adminsettings;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Value;

@Value
@Builder
@Schema(description = "AgenticFS 接入点候选；selectable 仅表示状态、RAM 开关及 VPC 匹配，不代替工作空间挂载授权校验")
public class AgenticFsAccessPointResult {
    String accessPointId;
    String accessPointName;
    String fileSystemId;
    String agenticSpaceId;
    String domainName;
    String vpcId;
    String vSwitchId;
    String status;
    Boolean enabledRam;
    boolean selectable;
    String unavailableReason;
}
