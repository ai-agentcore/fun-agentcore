package com.funagent.dto.result.admin;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "管理员概览：总用户数、活跃用户、AgentCore 工作空间数等")
public class AdminOverviewResult {

    @Schema(description = "总用户数量")
    private Long totalUsers;

    @Schema(description = "活跃用户数量")
    private Long activeUsers;

    @Schema(description = "AgentCore 工作空间数量（不含 Deleted）")
    private Long totalWorkspaces;

    @Schema(description = "状态为 Initialized 的 AgentCore 工作空间数量")
    private Long enabledWorkspaces;

    @Schema(description = "用户组数量")
    private Long totalUserGroups;
}
