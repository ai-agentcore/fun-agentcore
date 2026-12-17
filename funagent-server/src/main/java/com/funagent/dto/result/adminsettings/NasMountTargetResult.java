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
@Schema(description = "NAS 挂载点")
public class NasMountTargetResult {

    @Schema(description = "挂载点域名（MountTargetDomain）")
    private String mountTargetDomain;

    @Schema(description = "所属文件系统 ID")
    private String fileSystemId;

    @Schema(description = "关联的 VPC ID")
    private String vpcId;

    @Schema(description = "挂载点状态")
    private String status;

    @Schema(description = "网络类型")
    private String networkType;
}
