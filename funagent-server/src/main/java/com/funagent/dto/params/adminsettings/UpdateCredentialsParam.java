package com.funagent.dto.params.adminsettings;

import io.swagger.v3.oas.annotations.media.Schema;
import javax.validation.constraints.NotBlank;
import lombok.Data;

@Data
@Schema(description = "更新凭证：Access Key、Access Secret、STS Token（可选）")
public class UpdateCredentialsParam {

    @NotBlank
    @Schema(description = "Access Key")
    private String accessKey;

    @NotBlank
    @Schema(description = "Access Secret")
    private String accessSecret;

    @Schema(description = "STS Token，临时凭证时使用，可选")
    private String stsToken;

    @Schema(description = "阿里云账号 UID，用于 executionRoleArn 等，必填；会写入 web_properties.ALIYUN_UID")
    private String aliyunUid;
}
