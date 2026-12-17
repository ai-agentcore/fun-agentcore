package com.funagent.controller.developer;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.funagent.config.WebMvcConfig;
import com.funagent.dto.params.developer.auth.DeveloperLoginParam;
import com.funagent.dto.params.developer.auth.DeveloperRegisterParam;
import com.funagent.dto.params.developer.auth.DeveloperSsoLoginParam;
import com.funagent.dto.params.developer.auth.SendRegisterCodeParam;
import com.funagent.dto.result.common.AuthResult;
import com.funagent.dto.result.developer.auth.DeveloperRegisterResult;
import com.funagent.dto.result.developer.auth.DingtalkAuthorizeUrlResult;
import com.funagent.dto.result.developer.auth.FeishuAuthorizeUrlResult;
import com.funagent.dto.result.developer.auth.OidcAuthorizeUrlResult;
import com.funagent.dto.result.developer.auth.OidcCallbackResult;
import com.funagent.service.DeveloperAuthService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.test.web.servlet.MockMvc;

@ExtendWith(SpringExtension.class)
@WebMvcTest(DeveloperAuthController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import({WebMvcConfig.class, DeveloperAuthController.class})
class DeveloperAuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private DeveloperAuthService developerAuthService;

    @BeforeEach
    void setUp() {
        // Common setup if needed
    }

    @Test
    void loginByEmail_shouldCallServiceAndReturnOk() throws Exception {
        DeveloperLoginParam param = new DeveloperLoginParam();
        param.setEmail("test@example.com");
        param.setPassword("password123");
        AuthResult expected = AuthResult.builder().build();
        when(developerAuthService.loginByEmail(any(DeveloperLoginParam.class))).thenReturn(expected);

        mockMvc.perform(post("/api/developer/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(param)))
                .andExpect(status().isOk());

        verify(developerAuthService).loginByEmail(any(DeveloperLoginParam.class));
    }

    @Test
    void loginBySso_shouldCallServiceAndReturnOk() throws Exception {
        DeveloperSsoLoginParam param = new DeveloperSsoLoginParam();
        param.setIdToken("id-token-123");
        AuthResult expected = AuthResult.builder().build();
        when(developerAuthService.loginBySso(any(DeveloperSsoLoginParam.class))).thenReturn(expected);

        mockMvc.perform(post("/api/developer/login/sso")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(param)))
                .andExpect(status().isOk());

        verify(developerAuthService).loginBySso(any(DeveloperSsoLoginParam.class));
    }

    @Test
    void getOidcAuthorizeUrl_shouldCallServiceAndReturnOk() throws Exception {
        OidcAuthorizeUrlResult expected = new OidcAuthorizeUrlResult();
        expected.setAuthorizationUrl("https://idp/authorize");
        when(developerAuthService.getOidcAuthorizeUrl(any(String.class))).thenReturn(expected);

        mockMvc.perform(get("/api/developer/auth/sso/authorize"))
                .andExpect(status().isOk());

        verify(developerAuthService).getOidcAuthorizeUrl(any(String.class));
    }

    @Test
    void oidcCallback_shouldRedirect() throws Exception {
        OidcCallbackResult result = OidcCallbackResult.builder()
                .redirectUrl("https://frontend/callback?token=xxx")
                .accessToken("token-xxx")
                .expiresIn(86400L)
                .build();
        when(developerAuthService.handleOidcCallback(eq("code1"), eq("state1"), any(String.class)))
                .thenReturn(result);

        mockMvc.perform(get("/api/developer/auth/sso/callback")
                        .param("code", "code1")
                        .param("state", "state1"))
                .andExpect(status().isFound());
    }

    @Test
    void getFeishuAuthorizeUrl_shouldCallServiceAndReturnOk() throws Exception {
        FeishuAuthorizeUrlResult expected = FeishuAuthorizeUrlResult.builder()
                .enabled(true)
                .clientId("cli_test")
                .redirectUri("https://api.example.com/api/developer/auth/feishu-sso/callback")
                .state("st1")
                .build();
        when(developerAuthService.getFeishuAuthorizeUrl(any(String.class))).thenReturn(expected);

        mockMvc.perform(get("/api/developer/auth/feishu/authorize"))
                .andExpect(status().isOk());

        verify(developerAuthService).getFeishuAuthorizeUrl(any(String.class));
    }

    @Test
    void feishuSsoCallback_shouldRedirect() throws Exception {
        OidcCallbackResult result = OidcCallbackResult.builder()
                .redirectUrl("https://frontend/square")
                .accessToken("token-feishu")
                .expiresIn(86400L)
                .build();
        when(developerAuthService.handleFeishuSsoCallback(eq("c1"), eq("s1"), any(String.class)))
                .thenReturn(result);

        mockMvc.perform(get("/api/developer/auth/feishu-sso/callback")
                        .param("code", "c1")
                        .param("state", "s1"))
                .andExpect(status().isFound());
    }

    @Test
    void getDingtalkAuthorizeUrl_shouldCallServiceAndReturnOk() throws Exception {
        DingtalkAuthorizeUrlResult expected = DingtalkAuthorizeUrlResult.builder()
                .enabled(true)
                .clientId("ding_test")
                .redirectUri("https://api.example.com/api/developer/auth/dingtalk-sso/callback")
                .state("st-dt")
                .build();
        when(developerAuthService.getDingtalkAuthorizeUrl(any(String.class))).thenReturn(expected);

        mockMvc.perform(get("/api/developer/auth/dingtalk/authorize"))
                .andExpect(status().isOk());

        verify(developerAuthService).getDingtalkAuthorizeUrl(any(String.class));
    }

    @Test
    void dingtalkSsoCallback_shouldRedirect() throws Exception {
        OidcCallbackResult result = OidcCallbackResult.builder()
                .redirectUrl("https://frontend/square")
                .accessToken("token-dt")
                .expiresIn(86400L)
                .build();
        when(developerAuthService.buildDingtalkOAuthCallbackUrl(any(String.class)))
                .thenReturn("https://api.example.com/api/developer/auth/dingtalk-sso/callback");
        when(developerAuthService.handleDingtalkSsoCallback(eq("c1"), eq("ac1"), eq("s1"), any(String.class)))
                .thenReturn(result);

        mockMvc.perform(get("/api/developer/auth/dingtalk-sso/callback")
                        .param("code", "c1")
                        .param("authCode", "ac1")
                        .param("state", "s1"))
                .andExpect(status().isFound());
    }

    @Test
    void sendRegisterCode_shouldCallServiceAndReturnOk() throws Exception {
        SendRegisterCodeParam param = new SendRegisterCodeParam();
        param.setEmail("register@example.com");

        mockMvc.perform(post("/api/developer/auth/send-register-code")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(param)))
                .andExpect(status().isOk());

        verify(developerAuthService).sendRegisterCode(any(SendRegisterCodeParam.class));
    }

    @Test
    void register_shouldCallServiceAndReturnOk() throws Exception {
        DeveloperRegisterParam param = new DeveloperRegisterParam();
        param.setName("Test User");
        param.setEmail("new@example.com");
        param.setPassword("password123");
        param.setVerificationCode("123456");
        DeveloperRegisterResult expected = new DeveloperRegisterResult();
        expected.setUserId("user-1");
        when(developerAuthService.register(any(DeveloperRegisterParam.class))).thenReturn(expected);

        mockMvc.perform(post("/api/developer/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(param)))
                .andExpect(status().isOk());

        verify(developerAuthService).register(any(DeveloperRegisterParam.class));
    }

    @Test
    @WithMockUser(roles = "DEVELOPER")
    void logout_shouldReturnOk() throws Exception {
        mockMvc.perform(post("/api/developer/logout").with(csrf()))
                .andExpect(status().isOk());
    }
}
