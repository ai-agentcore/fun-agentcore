package com.funagent.dto.params.agentcore.knowledgebase;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Map;
import javax.validation.Valid;
import javax.validation.constraints.*;
import lombok.Data;
import lombok.NoArgsConstructor;

/** FunAgent-owned contract derived from the published OpenAPI schema. */
@Data
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "ListChunksParam")
public class ListChunksParam {

    @Schema(description = "可选。指定时仅查询该资产当前已发布代次的 Chunk；省略时查询整个知识库。")
    private String assetId;

    @Schema(description = "按切片正文关键词过滤，最长 1024 个字符；仅指定 assetId 时允许使用，否则返回 InvalidParameter。")
    @Size(max = 1024)
    private String keyword;

    @Schema(description = "true 仅查询启用的切片，false 仅查询禁用的切片；省略时不按启用状态过滤。")
    private Boolean enabled;

    @Schema(description = "取值范围为 0～100；省略或传入 0 时按 20 返回。")
    @Min(0L)
    @Max(100L)
    private Integer maxResults;

    @Schema(description = "上一次响应返回的 nextToken，绑定租户、工作空间、知识库、过滤条件和排序，不可跨范围复用。指定 assetId 时还绑定当前发布结果，发布结果变化返回 VersionConflict（409）。跨资产分页按 assetId、chunkSeq 排序，不承诺全库快照。")
    private String nextToken;


}
