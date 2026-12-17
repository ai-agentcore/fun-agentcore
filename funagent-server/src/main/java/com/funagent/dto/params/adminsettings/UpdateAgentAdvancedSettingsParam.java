package com.funagent.dto.params.adminsettings;

import com.funagent.dto.result.adminsettings.AgentNetworkOption;
import com.funagent.dto.result.adminsettings.AgentOssMountOption;
import com.funagent.dto.result.adminsettings.AgentSlsLoggingOption;
import com.funagent.dto.result.adminsettings.AgenticFsMountOption;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import lombok.Data;

@Data
@Schema(description = "更新指定工作空间和 Agent 类型的高级配置选项")
public class UpdateAgentAdvancedSettingsParam {

    @Schema(description = "网络访问预配置列表")
    private List<AgentNetworkOption> networkOptions;

    @Schema(description = "SLS 日志预配置列表；仅 CustomAgent 支持")
    private List<AgentSlsLoggingOption> loggingOptions;

    @Schema(description = "OSS 挂载预配置列表")
    private List<AgentOssMountOption> ossMountOptions;

    @Schema(description = "AgenticFS 挂载预配置列表")
    private List<AgenticFsMountOption> agenticFsMountOptions;
}
