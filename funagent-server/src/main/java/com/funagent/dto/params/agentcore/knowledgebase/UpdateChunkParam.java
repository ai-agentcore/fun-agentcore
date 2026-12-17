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
@Schema(description = "UpdateChunkParam")
public class UpdateChunkParam {

    @Schema(description = "原样回传 GetChunk、ListChunks 或 SearchKnowledgeBase 返回的 chunkToken，不解析或自行生成；请求开始时已过期返回 Chunk.VersionConflict。", required = true)
    @NotNull
    private String chunkToken;

    @Schema(description = "替换切片正文，最长 32768 个字符；新代次发布前重新生成受影响向量。省略时保留原正文。")
    @Size(max = 32768)
    private String content;

    @Schema(description = "true 启用，false 禁用；纯启停只修改请求开始确定的已发布结果，期间不追随新结果。索引异步同步，检索可能短暂延迟。省略时保留原启用状态。")
    private Boolean enabled;


}
