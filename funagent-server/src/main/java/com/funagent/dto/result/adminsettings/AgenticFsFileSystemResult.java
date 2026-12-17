package com.funagent.dto.result.adminsettings;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Value;

@Value
@Builder
@Schema(description = "当前地域的 AgenticFS 文件系统")
public class AgenticFsFileSystemResult {
    String fileSystemId;
    String description;
    String regionId;
    String zoneId;
    String storageType;
    String protocolType;
    String status;
}
