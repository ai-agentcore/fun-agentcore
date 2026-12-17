package com.funagent.dto.params.adminsettings;

import io.swagger.v3.oas.annotations.media.Schema;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import lombok.Data;

@Data
@Schema(description = "邮件服务配置：SMTP 服务器、端口、发件人、加密方式等")
public class UpdateEmailConfigParam {

    @NotBlank
    @Schema(description = "SMTP 服务器")
    private String smtpHost;
    @NotNull
    @Schema(description = "SMTP 端口")
    private Integer smtpPort;
    @NotBlank
    @Schema(description = "发件人邮箱")
    private String fromEmail;
    @Schema(description = "发件人名称")
    private String fromName;
    @Schema(description = "邮箱账号")
    private String username;
    @Schema(description = "授权密码")
    private String password;
    @Schema(description = "加密方式：NONE, SSL, TLS")
    private String encryption;
}
