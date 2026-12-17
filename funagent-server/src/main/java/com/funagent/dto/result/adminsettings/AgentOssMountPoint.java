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
@Schema(description = "AgentCore OSS 挂载点")
public class AgentOssMountPoint {

    @Schema(description = "OSS Bucket 名称")
    private String bucketName;

    @Schema(description = "Bucket 内目录")
    private String path;

    @Schema(description = "Agent 内挂载路径")
    private String mountPath;

    @Schema(description = "是否只读")
    private Boolean readOnly;
}
