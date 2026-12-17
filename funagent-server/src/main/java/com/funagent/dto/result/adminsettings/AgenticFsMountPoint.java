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
@Schema(description = "AgentCore AgenticFS 挂载点")
public class AgenticFsMountPoint {

    @Schema(description = "AgenticFS 服务地址")
    private String server;

    @Schema(description = "服务端目录")
    private String path;

    @Schema(description = "Agent 内挂载路径")
    private String mountPath;

    @Schema(description = "是否只读")
    private Boolean readOnly;
}
