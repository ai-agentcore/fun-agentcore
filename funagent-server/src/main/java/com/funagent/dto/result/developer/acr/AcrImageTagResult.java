package com.funagent.dto.result.developer.acr;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "ACR 镜像版本（tag）项")
public class AcrImageTagResult {

    @Schema(description = "镜像 tag")
    private String tag;

    @Schema(description = "镜像大小（字节）")
    private Long imageSize;

    @Schema(description = "镜像摘要 digest")
    private String digest;

    @Schema(description = "最近推送时间（毫秒时间戳或 ISO 字符串）")
    private String imageUpdate;
}
