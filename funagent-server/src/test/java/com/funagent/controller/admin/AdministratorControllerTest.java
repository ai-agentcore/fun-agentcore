package com.funagent.controller.admin;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.funagent.config.WebMvcConfig;
import com.funagent.dto.params.admin.CreateAdministratorParam;
import com.funagent.dto.params.admin.ResetPasswordParam;
import com.funagent.dto.params.login.LoginParam;
import com.funagent.dto.result.admin.AdminResult;
import com.funagent.dto.result.common.AuthResult;
import com.funagent.service.AdministratorService;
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
@WebMvcTest(AdministratorController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import({WebMvcConfig.class, AdministratorController.class})
class AdministratorControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private AdministratorService administratorService;

    @BeforeEach
    void setUp() {
        // Common setup if needed
    }

    @Test
    void login_shouldCallServiceAndReturnOk() throws Exception {
        LoginParam param = new LoginParam();
        param.setUsername("admin");
        param.setPassword("password");
        when(administratorService.login(eq("admin"), eq("password"))).thenReturn(AuthResult.builder().build());

        mockMvc.perform(post("/api/admins/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(param)))
                .andExpect(status().isOk());

        verify(administratorService).login("admin", "password");
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void logout_shouldReturnOk() throws Exception {
        mockMvc.perform(post("/api/admins/logout").with(csrf()))
                .andExpect(status().isOk());
    }

    @Test
    void needInit_shouldCallServiceAndReturnOk() throws Exception {
        when(administratorService.needInit()).thenReturn(false);

        mockMvc.perform(get("/api/admins/need-init"))
                .andExpect(status().isOk());

        verify(administratorService).needInit();
    }

    @Test
    void initAdmin_shouldCallServiceAndReturnOk() throws Exception {
        CreateAdministratorParam param = new CreateAdministratorParam();
        param.setUsername("admin");
        param.setPassword("password");
        AdminResult expected = new AdminResult();
        when(administratorService.initAdmin(eq("admin"), eq("password"))).thenReturn(expected);

        mockMvc.perform(post("/api/admins/init")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(param)))
                .andExpect(status().isOk());

        verify(administratorService).initAdmin("admin", "password");
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void resetPassword_shouldCallServiceAndReturnOk() throws Exception {
        ResetPasswordParam param = new ResetPasswordParam();
        param.setOldPassword("old");
        param.setNewPassword("NewPass12!");

        mockMvc.perform(patch("/api/admins/password")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(param)))
                .andExpect(status().isOk());

        verify(administratorService).resetPassword("old", "NewPass12!");
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void getAdministrator_shouldCallServiceAndReturnOk() throws Exception {
        AdminResult expected = new AdminResult();
        when(administratorService.getAdministrator()).thenReturn(expected);

        mockMvc.perform(get("/api/admins"))
                .andExpect(status().isOk());

        verify(administratorService).getAdministrator();
    }
}
