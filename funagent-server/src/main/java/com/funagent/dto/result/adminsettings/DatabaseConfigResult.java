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
@Schema(description = "数据库配置（来自启动时环境变量/配置）")
public class DatabaseConfigResult {

    @Schema(description = "数据库主机")
    private String host;
    @Schema(description = "数据库端口")
    private Integer port;
    @Schema(description = "数据库名")
    private String databaseName;
    @Schema(description = "用户名")
    private String username;
    @Schema(description = "是否已配置密码")
    private Boolean passwordConfigured;
}
