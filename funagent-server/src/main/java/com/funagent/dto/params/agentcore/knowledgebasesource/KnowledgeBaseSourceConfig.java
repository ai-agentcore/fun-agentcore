package com.funagent.dto.params.agentcore.knowledgebasesource;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import javax.validation.Valid;
import javax.validation.constraints.NotNull;
import lombok.Data;

@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
public class KnowledgeBaseSourceConfig {
    private String description;
    private String filterPattern = "{}";
    @NotNull @Valid
    private KnowledgeBaseSourceParameters source;
    @NotNull
    @Schema(description = "向当前知识库写入资料的 RAM 执行角色名称")
    private String roleName;
    @Valid
    private KnowledgeBaseSourceRunOptions runOptions;
}
