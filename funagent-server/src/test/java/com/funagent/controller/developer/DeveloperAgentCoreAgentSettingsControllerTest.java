package com.funagent.controller.developer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.funagent.dto.result.adminsettings.AgentAdvancedSettingsResult;
import com.funagent.service.AgentAdvancedSettingsService;
import com.funagent.service.AgentCoreAccessControlService;
import com.funagent.support.enums.AgentAdvancedSettingType;
import org.junit.jupiter.api.Test;

class DeveloperAgentCoreAgentSettingsControllerTest {

    private final AgentAdvancedSettingsService settingsService =
            mock(AgentAdvancedSettingsService.class);
    private final AgentCoreAccessControlService accessControlService =
            mock(AgentCoreAccessControlService.class);
    private final DeveloperAgentCoreAgentSettingsController controller =
            new DeveloperAgentCoreAgentSettingsController(settingsService, accessControlService);

    @Test
    void getAgentSettings_shouldCheckWorkspaceAccessBeforeReturningSettings() {
        AgentAdvancedSettingsResult expected = AgentAdvancedSettingsResult.builder()
                .workspaceId("ws-1")
                .agentType("CustomAgent")
                .build();
        when(settingsService.getSettings("ws-1", AgentAdvancedSettingType.CUSTOM_AGENT))
                .thenReturn(expected);

        AgentAdvancedSettingsResult actual =
                controller.getAgentSettings("ws-1", "CustomAgent");

        assertThat(actual).isSameAs(expected);
        verify(accessControlService).assertCurrentUserWorkspaceAccess("ws-1");
        verify(settingsService).getSettings("ws-1", AgentAdvancedSettingType.CUSTOM_AGENT);
    }
}
