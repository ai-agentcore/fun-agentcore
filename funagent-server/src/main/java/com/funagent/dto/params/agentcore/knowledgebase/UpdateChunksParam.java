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
@Schema(description = "UpdateChunksParam")
public class UpdateChunksParam {

    @Schema(description = "1 至 100 项，chunkSeq 不得重复。按请求开始读取的已发布结果校验所有令牌并固定写入目标。", required = true)
    @NotNull
    @Valid
    private List<ChunksItem> chunks;


    @Data
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class ChunksItem {
        @Schema(description = "切片序号", required = true)
        @NotNull
        @Min(1L)
        private Integer chunkSeq;

        @Schema(description = "原样回传查询返回的 chunkToken，请求开始已过期返回 Chunk.VersionConflict。", required = true)
        @NotNull
        private String chunkToken;

        @Schema(description = "是否启用", required = true)
        @NotNull
        private Boolean enabled;

    }
}
