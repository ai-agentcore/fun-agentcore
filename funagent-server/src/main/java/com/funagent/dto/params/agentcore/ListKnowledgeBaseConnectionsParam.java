package com.funagent.dto.params.agentcore;

import io.swagger.v3.oas.annotations.media.Schema;
import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import lombok.Data;

@Data
@Schema(description = "知识库连接列表查询参数")
public class ListKnowledgeBaseConnectionsParam {

    @Min(1)
    @Max(100)
    @Schema(description = "每页条数，范围 1-100")
    private Integer maxResults;

    @Schema(description = "AgentCore 分页令牌")
    private String nextToken;

    @Schema(description = "知识库连接名称")
    private String name;

    @Schema(description = "名称搜索方式：accurate 或 blur")
    private String searchType;

    @Schema(description = "自定义标签")
    private String customTag;

}
