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
@Schema(description = "ChunkResult")
public class ChunkResult {

    @Schema(description = "Chunk 所属资产。")
    private String assetId;

    @Schema(description = "已发布资产内从 1 开始的逻辑序号；重切分可能改变序号，编辑时须同时回传该项 chunkToken。")
    private Integer chunkSeq;

    @Schema(description = "更新时原样回传的不透明令牌；请求开始时按当前发布结果校验，已过期则报错。纯启停开始后不追随并发发布的新结果，不解析或自行生成。")
    private String chunkToken;

    @Schema(description = "该已发布 Chunk 对应的原件文件名。")
    private String fileName;

    @Schema(description = "当前已发布 Chunk 正文。")
    private String content;

    @Schema(description = "Chunk 所在的标题层级路径；不可定位时不返回。")
    private String titlePath;

    @Schema(description = "沿用 EB 定位形式，如 PDF 的 p.3、PPT 的 s.2 或表格工作表名。人工编辑使映射失效时不返回旧位置。")
    private String sourceLocation;

    @Schema(description = "Chunk 正文的 UTF-16 码元数量，沿用 EB 的 ChunkSize 口径。")
    private Integer chunkSize;

    @Schema(description = "ISO 8601 UTC 时间。")
    private String createdAt;

    @Schema(description = "ISO 8601 UTC 时间。")
    private String updatedAt;

    @Schema(description = "禁用的 Chunk 不参与检索；Chunk 运维查询仍须管理权限。")
    private Boolean enabled;


}
