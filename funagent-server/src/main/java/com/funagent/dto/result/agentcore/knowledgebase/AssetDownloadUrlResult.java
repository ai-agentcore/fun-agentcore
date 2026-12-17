package com.funagent.dto.result.agentcore.knowledgebase;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Map;
import lombok.Data;
import lombok.NoArgsConstructor;

/** FunAgent-owned contract derived from the published OpenAPI schema. */
@Data
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "AssetDownloadUrlResult")
public class AssetDownloadUrlResult {

    @Schema(description = "下载目标资产。")
    private String assetId;

    @Schema(description = "仅授权下载该已发布 original 对象的短期预签名 GET URL，统一使用 OSS 公网地址；不返回长期凭据，不记入普通日志。")
    private String downloadUrl;

    @Schema(description = "ISO 8601 UTC 时间。")
    private String expiresAt;

    @Schema(description = "已发布原件的文件名。")
    private String fileName;

    @Schema(description = "已发布原件的 MIME 类型。")
    private String contentType;


}
