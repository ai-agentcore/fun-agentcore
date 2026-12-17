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
@Schema(description = "SearchKnowledgeBaseResult")
public class SearchKnowledgeBaseResult {

    @Schema(description = "本次知识库检索的服务端处理耗时，单位毫秒。")
    private Long timeSpent;

    @Schema(description = "keyword、vector、rrf、weighted 或 rerank，标明实际最终排序阶段；不替代 scores 明细。", allowableValues = {"keyword", "vector", "rrf", "weighted", "rerank"})
    private String scoreType;

    @Schema(description = "最终授权且已发布的候选；可能少于 topK。后端失败返回错误，不以空结果伪装成功。")
    private List<ChunksItem> chunks;


    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class ChunksItemScores {
        @Schema(description = "向量通道归一化分数，未参与时不返回。")
        private Double vector;

        @Schema(description = "关键词通道归一化分数，未参与时不返回。")
        private Double keyword;

        @Schema(description = "融合阶段归一化分数，未参与时不返回。")
        private Double fusion;

        @Schema(description = "重排阶段归一化分数，未参与时不返回。")
        private Double rerank;

    }

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class ChunksItem {
        @Schema(description = "命中 Chunk 所属资产。")
        private String assetId;

        @Schema(description = "命中资产的显示名称。")
        private String assetName;

        @Schema(description = "已发布资产内从 1 开始的逻辑序号。")
        private Integer chunkSeq;

        @Schema(description = "更新时原样回传的不透明令牌；请求开始时按当前发布结果校验，已过期则报错。纯启停开始后不追随并发发布的新结果，不解析或自行生成。")
        private String chunkToken;

        @Schema(description = "与已发布原件一致的文件名，不受资产显示名称修改影响。")
        private String fileName;

        @Schema(description = "通过权限、启用状态和发布版本校验的 Chunk 正文。")
        private String content;

        @Schema(description = "命中 Chunk 所属标题层级；不可定位时不返回。")
        private String titlePath;

        @Schema(description = "PDF 页如 p.3、PPT 页如 s.2 或工作表名；不可映射时不返回。")
        private String sourceLocation;

        @Schema(description = "按 scoreType 解释的排序分数，不保证归一化；不同模式或查询间不可直接比较。")
        private Double score;

        @Schema(description = "保留向量、关键词、融合、重排四阶段归一化分数明细，未参与的阶段不返回。")
        private ChunksItemScores scores;

    }
}
