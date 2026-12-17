package com.funagent.dto.result.adminsettings;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "AgentCore AgenticFS 挂载预配置")
public class AgenticFsMountOption {

    @Schema(description = "预配置 ID")
    private String id;

    @Schema(description = "预配置名称")
    private String name;

    @Schema(description = "挂载点列表")
    private List<AgenticFsMountPoint> mounts;
}
