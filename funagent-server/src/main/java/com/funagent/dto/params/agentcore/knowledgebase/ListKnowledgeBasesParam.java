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
@Schema(description = "ListKnowledgeBasesParam")
public class ListKnowledgeBasesParam {

    @Schema(description = "未传或传 0 时使用默认值 20，取值范围为 0～100。")
    @Min(0L)
    @Max(100L)
    private Integer maxResults;

    @Schema(description = "首次查询不传；后续传入上一次响应中的 nextToken。")
    private String nextToken;


}
