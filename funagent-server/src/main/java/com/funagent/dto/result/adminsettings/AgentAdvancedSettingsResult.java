package com.funagent.dto.result.adminsettings;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "指定工作空间和 Agent 类型可用的高级配置选项")
public class AgentAdvancedSettingsResult {

    @Schema(description = "AgentCore 工作空间 ID")
    private String workspaceId;

    @Schema(description = "Agent 类型：ManagedAgent / CustomAgent")
    private String agentType;

    @Schema(description = "网络访问预配置列表")
    private List<AgentNetworkOption> networkOptions;

    @Schema(description = "SLS 日志预配置列表；仅 CustomAgent 返回")
    private List<AgentSlsLoggingOption> loggingOptions;

    @Schema(description = "OSS 挂载预配置列表")
    private List<AgentOssMountOption> ossMountOptions;

    @Schema(description = "AgenticFS 挂载预配置列表")
    private List<AgenticFsMountOption> agenticFsMountOptions;
}
