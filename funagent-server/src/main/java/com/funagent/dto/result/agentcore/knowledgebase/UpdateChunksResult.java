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
@Schema(description = "UpdateChunksResult")
public class UpdateChunksResult {

    @Schema(description = "处理目标资产。")
    private String assetId;

    @Schema(description = "目标知识库。")
    private String knowledgeBaseId;

    @Schema(description = "目标工作空间。")
    private String workspaceId;

    @Schema(description = "UpdateChunk 或 UpdateChunks 的受理或执行结果；同步 Chunk 启停响应的 COMPLETED 仅表示本次写入结束，不改变资产原处理状态。异步内容编辑的受理和幂等重放结果不代表文档当前状态，文档状态通过 GetAsset 查询。", allowableValues = {"UPLOADING", "PENDING", "PROCESSING", "COMPLETED", "FAILED", "DELETING", "DELETED"})
    private String status;

    @Schema(description = "考虑禁用和墓碑后的已发布结果可用性。")
    private Boolean publishedResultAvailable;

    @Schema(description = "UpdateChunk 或 UpdateChunks 返回的逐项结果。同步启停直接返回最终结果；异步内容编辑返回受理结果，幂等重放返回已记录的请求结果。文档当前状态通过 GetAsset 查询，GetAsset 不返回此字段。逐项结果不由接口顶层 success 表示。")
    private ChunkUpdate chunkUpdate;

    @Schema(description = "当前处理的脱敏错误摘要。")
    private LastError lastError;

    @Schema(description = "ISO 8601 UTC 时间。")
    private String updatedAt;


    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class ChunkUpdateResultsItem {
        @Schema(description = "本次修改的目标序号。")
        private Integer chunkSeq;

        @Schema(description = "ACCEPTED 表示内容编辑已受理但未完成；SUCCEEDED 表示纯启停已写入请求开始确定的目标或内容编辑已发布；不承诺并发发布的新结果继承启停。FAILED 表示该项未完成。", allowableValues = {"ACCEPTED", "SUCCEEDED", "FAILED"})
        private String status;

        @Schema(description = "仅终态返回：SUCCEEDED 为 true，FAILED 为 false；ACCEPTED 时不返回，不能将已受理当成写入成功。与表示请求受理或查询成功的接口顶层 success 独立。")
        private Boolean success;

        @Schema(description = "失败时的脱敏原因；不包含内部任务、执行或物理存储标识。")
        private String failureReason;

    }

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class ChunkUpdate {
        @Schema(description = "仅异步内容编辑返回原 UpdateChunk 的 clientToken，用于幂等重试；GetAsset 不接收或返回 clientToken。纯启停不创建异步回执。同一资产内不同参数复用同 token 返回 IdempotencyConflict。")
        private String clientToken;

        @Schema(description = "本次 UpdateChunk 或 UpdateChunks 的逐项结果。纯启停同步返回 SUCCEEDED/FAILED，批量允许部分成功；内容编辑先返回 ACCEPTED，幂等重放可返回已记录的处理结果。当前文档是否完成通过 GetAsset 的 status 判断。逐项结果与顶层 success 独立。")
        private List<ChunkUpdateResultsItem> results;

        @Schema(description = "本次提交的 Chunk 数量；UpdateChunk 为 1，UpdateChunks 为 1 至 100。")
        private Integer totalCount;

        @Schema(description = "本次 FAILED 项数量；异步内容编辑仍为 ACCEPTED 时，不能将 0 视为修改成功。")
        private Integer failedCount;

        @Schema(description = "预留的幂等结果保留截止时间，当前未输出；不作为文档状态查询或自动重试的依据。")
        private String expiresAt;

    }

    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class LastError {
        @Schema(description = "稳定的产品错误码；不返回内部任务标识、堆栈或存储地址。")
        private String code;

        @Schema(description = "可向用户展示的脱敏错误摘要。")
        private String message;

    }
}
