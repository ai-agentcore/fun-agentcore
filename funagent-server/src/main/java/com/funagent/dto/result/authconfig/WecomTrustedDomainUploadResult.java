package com.funagent.dto.result.authconfig;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "企业微信可信域名校验文件上传结果")
public class WecomTrustedDomainUploadResult {

    @Schema(description = "已保存的文件名（位于 Web 根路径可访问的 static 目录）")
    private String fileName;
}
