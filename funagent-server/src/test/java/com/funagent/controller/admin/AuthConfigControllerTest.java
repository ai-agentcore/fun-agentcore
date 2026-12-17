package com.funagent.controller.admin;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.funagent.dto.params.authconfig.UpdateAllowRegistrationParam;
import com.funagent.dto.params.authconfig.UpdateDingtalkConfigParam;
import com.funagent.dto.params.authconfig.UpdateSsoConfigParam;
import com.funagent.dto.result.authconfig.AllowRegistrationResult;
import com.funagent.dto.result.authconfig.AuthConfigResult;
import com.funagent.dto.result.authconfig.DingtalkConfigResult;
import com.funagent.dto.result.authconfig.SsoConfigResult;
import com.funagent.config.WebMvcConfig;
import com.funagent.service.AuthConfigService;
import com.fasterxml.jackson.databind.ObjectMapper;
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
@WebMvcTest(AuthConfigController.class)
@Import({WebMvcConfig.class, AuthConfigController.class})
@WithMockUser(roles = "ADMIN")
class AuthConfigControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private AuthConfigService authConfigService;

    @BeforeEach
    void setUp() {
        // Common setup if needed
    }

    @Test
    void getAuthConfig_shouldCallServiceAndReturnOk() throws Exception {
        AuthConfigResult expected = new AuthConfigResult();
        when(authConfigService.getAuthConfig()).thenReturn(expected);

        mockMvc.perform(get("/api/auth-config"))
                .andExpect(status().isOk());

        verify(authConfigService).getAuthConfig();
    }

    @Test
    void updateAllowUserRegistration_shouldCallServiceAndReturnOk() throws Exception {
        UpdateAllowRegistrationParam param = new UpdateAllowRegistrationParam();
        param.setAllowUserRegistration(true);
        AllowRegistrationResult expected = AllowRegistrationResult.builder().allowUserRegistration(true).build();
        when(authConfigService.updateAllowUserRegistration(any(UpdateAllowRegistrationParam.class))).thenReturn(expected);

        mockMvc.perform(put("/api/auth-config/allow-registration")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(param)))
                .andExpect(status().isOk());

        verify(authConfigService).updateAllowUserRegistration(any(UpdateAllowRegistrationParam.class));
    }

    @Test
    void updateSsoConfig_whenUseSsoTrueWithoutRequiredFields_shouldReturn400() throws Exception {
        UpdateSsoConfigParam param = new UpdateSsoConfigParam();
        param.setUseSso(true);
        param.setSsoProtocolType("OIDC");

        mockMvc.perform(put("/api/auth-config/sso")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(param)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void updateSsoConfig_whenUseSsoTrueAndProtocolNotOidc_shouldReturn400() throws Exception {
        UpdateSsoConfigParam param = new UpdateSsoConfigParam();
        param.setUseSso(true);
        param.setSsoProtocolType("SAML");

        mockMvc.perform(put("/api/auth-config/sso")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(param)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void updateSsoConfig_whenUseSsoTrueWithAllRequiredFields_shouldCallServiceAndReturnOk() throws Exception {
        UpdateSsoConfigParam param = new UpdateSsoConfigParam();
        param.setUseSso(true);
        param.setSsoProtocolType("OIDC");
        param.setAuthorizationUri("https://idp.example.com/authorize");
        param.setTokenUri("https://idp.example.com/token");
        param.setClientId("client-id");
        param.setScope("openid email");
        param.setRedirectUri("https://app.example.com/callback");
        param.setClientSecret("secret");
        SsoConfigResult expected = new SsoConfigResult();
        when(authConfigService.updateSsoConfig(any(UpdateSsoConfigParam.class))).thenReturn(expected);

        mockMvc.perform(put("/api/auth-config/sso")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(param)))
                .andExpect(status().isOk());

        verify(authConfigService).updateSsoConfig(any(UpdateSsoConfigParam.class));
    }

    @Test
    void getDingtalkConfig_shouldCallServiceAndReturnOk() throws Exception {
        DingtalkConfigResult expected = DingtalkConfigResult.builder()
                .dingtalkEnabled(true)
                .dingtalkAppId("app")
                .dingtalkAppSecret("********")
                .redirectUri("https://app.example.com/user")
                .build();
        when(authConfigService.getDingtalkConfig()).thenReturn(expected);

        mockMvc.perform(get("/api/auth-config/dingtalk"))
                .andExpect(status().isOk());

        verify(authConfigService).getDingtalkConfig();
    }

    @Test
    void updateDingtalkConfig_shouldCallServiceAndReturnOk() throws Exception {
        UpdateDingtalkConfigParam param = new UpdateDingtalkConfigParam();
        param.setDingtalkEnabled(true);
        param.setDingtalkAppId("ding1");
        param.setDingtalkAppSecret("secret1");
        param.setRedirectUri("https://app.example.com/");
        DingtalkConfigResult expected = DingtalkConfigResult.builder().dingtalkEnabled(true).build();
        when(authConfigService.updateDingtalkConfig(any(UpdateDingtalkConfigParam.class))).thenReturn(expected);

        mockMvc.perform(put("/api/auth-config/dingtalk")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(param)))
                .andExpect(status().isOk());

        verify(authConfigService).updateDingtalkConfig(any(UpdateDingtalkConfigParam.class));
    }
}
