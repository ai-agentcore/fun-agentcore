package com.funagent.service;

import com.funagent.dto.params.adminsettings.UpdateAgentAdvancedSettingsParam;
import com.funagent.dto.result.adminsettings.AgentAdvancedSettingsResult;
import com.funagent.support.enums.AgentAdvancedSettingType;

public interface AgentAdvancedSettingsService {

    AgentAdvancedSettingsResult getSettings(
            String workspaceId, AgentAdvancedSettingType agentType);

    AgentAdvancedSettingsResult updateSettings(
            String workspaceId,
            AgentAdvancedSettingType agentType,
            UpdateAgentAdvancedSettingsParam param);
}
