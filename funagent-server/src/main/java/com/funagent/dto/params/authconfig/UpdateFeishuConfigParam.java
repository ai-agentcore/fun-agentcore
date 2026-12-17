package com.funagent.dto.params.authconfig;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "更新飞书登录配置")
public class UpdateFeishuConfigParam {

    @Schema(description = "是否启用飞书登录")
    private Boolean feishuEnabled;

    @Schema(description = "飞书应用 App ID（client_id）")
    private String feishuAppId;

    @Schema(description = "飞书应用 App Secret；传空字符串表示清空；传 ******** 表示保持原值")
    private String feishuAppSecret;

    @Schema(description = "登录成功后浏览器跳转的前端完整 URL（http/https）")
    private String redirectUri;
}
