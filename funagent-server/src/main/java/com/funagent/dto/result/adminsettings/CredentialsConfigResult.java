package com.funagent.dto.result.adminsettings;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "凭证配置（accessKey 脱敏仅展示前6位，accessSecret 脱敏为 ******）")
public class CredentialsConfigResult {

    @Schema(description = "Access Key，脱敏：仅展示前6位，其余用 * 代替")
    private String accessKey;

    @Schema(description = "Access Secret，脱敏显示为 ******")
    private String accessSecret;

    @Schema(description = "STS Token，来自 key_credential 表")
    private String stsToken;

    @Schema(description = "阿里云账号 UID，来自 key_credential 关联配置（web_properties.ALIYUN_UID）")
    private String aliyunUid;

    @Schema(description = "创建时间")
    private LocalDateTime createdAt;

    @Schema(description = "更新时间")
    private LocalDateTime updatedAt;
}
