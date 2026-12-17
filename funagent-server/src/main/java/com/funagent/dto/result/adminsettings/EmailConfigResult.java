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
@Schema(description = "邮件服务配置（密码脱敏）")
public class EmailConfigResult {

    private String smtpHost;
    private Integer smtpPort;
    private String fromEmail;
    private String fromName;
    private String username;
    @Schema(description = "是否已配置授权密码")
    private Boolean passwordConfigured;
    private String encryption;
}
