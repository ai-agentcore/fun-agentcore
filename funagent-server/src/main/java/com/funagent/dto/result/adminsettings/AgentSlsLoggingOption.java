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
@Schema(description = "Custom Agent SLS 日志预配置")
public class AgentSlsLoggingOption {

    @Schema(description = "预配置 ID")
    private String id;

    @Schema(description = "预配置名称")
    private String name;

    @Schema(description = "SLS Project")
    private String project;

    @Schema(description = "SLS Logstore")
    private String logstore;
}
