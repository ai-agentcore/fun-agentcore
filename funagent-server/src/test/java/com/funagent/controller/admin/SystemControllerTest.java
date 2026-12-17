package com.funagent.controller.admin;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.funagent.dto.params.adminsettings.UpdateCredentialsParam;
import com.funagent.dto.params.adminsettings.UpdateAgentAdvancedSettingsParam;
import com.funagent.dto.params.adminsettings.UpdateEmailConfigParam;
import com.funagent.dto.params.authconfig.UpdateAllowRegistrationParam;
import com.funagent.dto.params.authconfig.UpdateSsoConfigParam;
import com.funagent.dto.result.admin.AdminOverviewResult;
import com.funagent.dto.result.admin.AnnouncementItemResult;
import com.funagent.dto.result.admin.VersionResult;
import com.funagent.dto.result.adminsettings.DatabaseConfigResult;
import com.funagent.dto.result.adminsettings.AgentAdvancedSettingsResult;
import com.funagent.dto.result.adminsettings.EmailConfigResult;
import com.funagent.dto.result.authconfig.AllowRegistrationResult;
import com.funagent.dto.result.authconfig.SsoConfigResult;
import com.funagent.service.AdminEmailSettingsService;
import com.funagent.service.AdminOverviewService;
import com.funagent.service.AgentAdvancedSettingsService;
import com.funagent.service.AnnouncementService;
import com.funagent.service.AuthConfigService;
import com.funagent.service.CredentialsConfigService;
import com.funagent.service.DatabaseConfigService;
import com.funagent.config.WebMvcConfig;
import com.funagent.service.VersionService;
import com.funagent.support.enums.AgentAdvancedSettingType;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Collections;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.test.web.servlet.MockMvc;

@ExtendWith(SpringExtension.class)
@WebMvcTest(SystemController.class)
@Import({WebMvcConfig.class, SystemController.class})
@WithMockUser(roles = "ADMIN")
class SystemControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private AdminOverviewService adminOverviewService;
    @MockBean
    private VersionService versionService;
    @MockBean
    private AnnouncementService announcementService;
    @MockBean
    private AdminEmailSettingsService adminEmailSettingsService;
    @MockBean
    private CredentialsConfigService credentialsConfigService;
    @MockBean
    private AuthConfigService authConfigService;
    @MockBean
    private DatabaseConfigService databaseConfigService;
    @MockBean
    private AgentAdvancedSettingsService agentAdvancedSettingsService;

    @BeforeEach
    void setUp() {
        // Common setup if needed
    }

    @Test
    void getOverview_shouldCallServiceAndReturnOk() throws Exception {
        when(adminOverviewService.getOverview()).thenReturn(new AdminOverviewResult());

        mockMvc.perform(get("/api/system/overview"))
                .andExpect(status().isOk());

        verify(adminOverviewService).getOverview();
    }

    @Test
    void getVersion_shouldCallServiceAndReturnOk() throws Exception {
        when(versionService.getVersion()).thenReturn(Collections.singletonList(new VersionResult()));

        mockMvc.perform(get("/api/system/version"))
                .andExpect(status().isOk());

        verify(versionService).getVersion();
    }

    @Test
    void getAnnouncements_shouldCallServiceAndReturnOk() throws Exception {
        when(announcementService.getAnnouncements()).thenReturn(Collections.emptyList());

        mockMvc.perform(get("/api/system/announcements"))
                .andExpect(status().isOk());

        verify(announcementService).getAnnouncements();
    }

    @Test
    void getEmailConfig_shouldCallServiceAndReturnOk() throws Exception {
        when(adminEmailSettingsService.getEmailConfig()).thenReturn(new EmailConfigResult());

        mockMvc.perform(get("/api/system/settings/email"))
                .andExpect(status().isOk());

        verify(adminEmailSettingsService).getEmailConfig();
    }

    @Test
    void updateEmailConfig_shouldCallServiceAndReturnOk() throws Exception {
        UpdateEmailConfigParam param = new UpdateEmailConfigParam();
        param.setSmtpHost("smtp.example.com");
        param.setSmtpPort(587);
        param.setFromEmail("noreply@example.com");
        when(adminEmailSettingsService.updateEmailConfig(any(UpdateEmailConfigParam.class))).thenReturn(new EmailConfigResult());

        mockMvc.perform(put("/api/system/settings/email")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(param)))
                .andExpect(status().isOk());

        verify(adminEmailSettingsService).updateEmailConfig(any(UpdateEmailConfigParam.class));
    }

    @Test
    void sendTestEmail_shouldCallServiceAndReturnOk() throws Exception {
        mockMvc.perform(post("/api/system/settings/email/test").with(csrf()).param("to", "test@example.com"))
                .andExpect(status().isOk());

        verify(adminEmailSettingsService).sendTestEmail("test@example.com");
    }

    @Test
    void updateCredentials_shouldCallServiceAndReturnOk() throws Exception {
        UpdateCredentialsParam param = new UpdateCredentialsParam();
        param.setAccessKey("key");
        param.setAccessSecret("secret");

        mockMvc.perform(put("/api/system/settings/credentials")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(param)))
                .andExpect(status().isOk());

        verify(credentialsConfigService).updateCredentials(any(UpdateCredentialsParam.class));
    }

    @Test
    void getDatabaseConfig_shouldCallServiceAndReturnOk() throws Exception {
        when(databaseConfigService.getDatabaseConfig()).thenReturn(new DatabaseConfigResult());

        mockMvc.perform(get("/api/system/settings/database"))
                .andExpect(status().isOk());

        verify(databaseConfigService).getDatabaseConfig();
    }

    @Test
    void getAllowUserRegistration_shouldCallServiceAndReturnOk() throws Exception {
        when(authConfigService.getAllowUserRegistration()).thenReturn(new AllowRegistrationResult());

        mockMvc.perform(get("/api/system/settings/auth/registration"))
                .andExpect(status().isOk());

        verify(authConfigService).getAllowUserRegistration();
    }

    @Test
    void updateAllowUserRegistration_shouldCallServiceAndReturnOk() throws Exception {
        UpdateAllowRegistrationParam param = new UpdateAllowRegistrationParam();
        param.setAllowUserRegistration(true);
        when(authConfigService.updateAllowUserRegistration(any(UpdateAllowRegistrationParam.class))).thenReturn(new AllowRegistrationResult());

        mockMvc.perform(put("/api/system/settings/auth/registration")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(param)))
                .andExpect(status().isOk());

        verify(authConfigService).updateAllowUserRegistration(any(UpdateAllowRegistrationParam.class));
    }

    @Test
    void getSsoConfig_shouldCallServiceAndReturnOk() throws Exception {
        when(authConfigService.getSsoConfig()).thenReturn(new SsoConfigResult());

        mockMvc.perform(get("/api/system/settings/auth/sso"))
                .andExpect(status().isOk());

        verify(authConfigService).getSsoConfig();
    }

    @Test
    void updateSsoConfig_shouldCallServiceAndReturnOk() throws Exception {
        UpdateSsoConfigParam param = new UpdateSsoConfigParam();
        when(authConfigService.updateSsoConfig(any(UpdateSsoConfigParam.class))).thenReturn(new SsoConfigResult());

        mockMvc.perform(put("/api/system/settings/auth/sso")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(param)))
                .andExpect(status().isOk());

        verify(authConfigService).updateSsoConfig(any(UpdateSsoConfigParam.class));
    }

    @Test
    void getAgentAdvancedSettings_shouldUseWorkspaceAndAgentType() throws Exception {
        when(agentAdvancedSettingsService.getSettings(
                        "ws-1", AgentAdvancedSettingType.MANAGED_AGENT))
                .thenReturn(new AgentAdvancedSettingsResult());

        mockMvc.perform(get("/api/system/workspaces/ws-1/agent-settings")
                        .param("agentType", "ManagedAgent"))
                .andExpect(status().isOk());

        verify(agentAdvancedSettingsService)
                .getSettings("ws-1", AgentAdvancedSettingType.MANAGED_AGENT);
    }

    @Test
    void updateAgentAdvancedSettings_shouldUseWorkspaceAndAgentType() throws Exception {
        when(agentAdvancedSettingsService.updateSettings(
                        any(String.class),
                        any(AgentAdvancedSettingType.class),
                        any(UpdateAgentAdvancedSettingsParam.class)))
                .thenReturn(new AgentAdvancedSettingsResult());

        mockMvc.perform(put("/api/system/workspaces/ws-1/agent-settings")
                        .with(csrf())
                        .param("agentType", "CustomAgent")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk());

        verify(agentAdvancedSettingsService)
                .updateSettings(
                        any(String.class),
                        any(AgentAdvancedSettingType.class),
                        any(UpdateAgentAdvancedSettingsParam.class));
    }
}
