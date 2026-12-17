package com.funagent.dto.params.agentcore.access;

import io.swagger.v3.oas.annotations.media.Schema;
import javax.validation.constraints.NotBlank;
import lombok.Data;

@Data
@Schema(description = "已选择资源的本地授权元数据；由资源目录查询结果回传，不触发额外的 AgentCore 查询")
public class SelectedResourceDetail {

    @NotBlank
    @Schema(description = "FunAgent 资源类型，例如 ManagedAgent、MemoryStore、Skill")
    private String resourceType;

    @NotBlank
    @Schema(description = "AgentCore 资源 ID；Skill 无独立 ID 时使用名称")
    private String resourceId;

    @NotBlank
    @Schema(description = "AgentCore 资源名称")
    private String resourceName;
}
