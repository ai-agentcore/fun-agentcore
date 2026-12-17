package com.funagent.dto.params.authconfig;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "更新钉钉登录配置")
public class UpdateDingtalkConfigParam {

    @Schema(description = "是否启用钉钉登录")
    private Boolean dingtalkEnabled;

    @Schema(description = "钉钉应用 AppKey（OAuth client_id）")
    private String dingtalkAppId;

    @Schema(description = "钉钉应用 AppSecret；传空字符串表示清空；传 ******** 表示保持原值")
    private String dingtalkAppSecret;

    @Schema(description = "登录成功后浏览器跳转的前端完整 URL（http/https）")
    private String redirectUri;
}
