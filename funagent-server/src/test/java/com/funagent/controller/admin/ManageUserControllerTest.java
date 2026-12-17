package com.funagent.controller.admin;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.funagent.config.WebMvcConfig;
import com.funagent.dto.params.manageuser.BatchCreateUserParam;
import com.funagent.dto.params.manageuser.CreateUserParam;
import com.funagent.dto.params.manageuser.UpdateUserBasicParam;
import com.funagent.dto.result.agentcore.access.UserWorkspaceQuotaResult;
import com.funagent.dto.result.agentcore.access.WorkspaceResourceAuthorizationResult;
import com.funagent.dto.result.common.PageResult;
import com.funagent.dto.result.usermanager.BatchCreateUserResult;
import com.funagent.dto.result.usermanager.UserDetailResult;
import com.funagent.dto.result.usermanager.UserListItemResult;
import com.funagent.service.AgentCoreAccessControlService;
import com.funagent.service.CsvUserImportJobRunner;
import com.funagent.service.UserManagerService;
import java.util.Collections;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.test.web.servlet.MockMvc;

@ExtendWith(SpringExtension.class)
@WebMvcTest(ManageUserController.class)
@Import({WebMvcConfig.class, ManageUserController.class})
@WithMockUser(roles = "ADMIN")
class ManageUserControllerTest {

    private static final String USER_ID = "user-1";
    private static final String WORKSPACE_ID = "workspace-1";

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;

    @MockBean private UserManagerService userManagerService;
    @MockBean private CsvUserImportJobRunner csvUserImportJobRunner;
    @MockBean private AgentCoreAccessControlService accessControlService;

    @Test
    void createUser_shouldCallService() throws Exception {
        CreateUserParam param = new CreateUserParam();
        param.setUsername("user1");
        param.setEmail("user@example.com");
        param.setUserGroupId("group-1");
        when(userManagerService.createUser(any(CreateUserParam.class))).thenReturn(new UserDetailResult());

        mockMvc.perform(post("/api/manage/users")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(param)))
                .andExpect(status().isOk());

        verify(userManagerService).createUser(any(CreateUserParam.class));
    }

    @Test
    void batchAndCsvImportRoutesRemainAvailable() throws Exception {
        BatchCreateUserParam param = new BatchCreateUserParam();
        param.setUsers(Collections.emptyList());
        when(userManagerService.batchCreateUsers(any(BatchCreateUserParam.class)))
                .thenReturn(new BatchCreateUserResult());
        mockMvc.perform(post("/api/manage/users/batch")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(param)))
                .andExpect(status().isOk());

        when(userManagerService.enqueueCsvUserImport(any())).thenReturn("task-1");
        MockMultipartFile file =
                new MockMultipartFile("file", "users.csv", "text/csv", "username,email".getBytes());
        mockMvc.perform(multipart("/api/manage/users/import-csv").file(file).with(csrf()))
                .andExpect(status().isOk());
        verify(csvUserImportJobRunner).runAsync("task-1");
    }

    @Test
    void listUsers_doesNotLoadLegacyResourceCounts() throws Exception {
        when(userManagerService.listUsers(isNull(), isNull(), any(Pageable.class), eq(false)))
                .thenReturn(PageResult.<UserListItemResult>empty(1, 10));

        mockMvc.perform(get("/api/manage/users").param("pageNumber", "1").param("pageSize", "10"))
                .andExpect(status().isOk());

        verify(userManagerService).listUsers(isNull(), isNull(), any(Pageable.class), eq(false));
    }

    @Test
    void workspaceAndResourceRoutesUseAgentCoreAccessService() throws Exception {
        when(accessControlService.listUserWorkspaces(USER_ID)).thenReturn(Collections.emptyList());
        when(accessControlService.getUserResources(USER_ID, WORKSPACE_ID))
                .thenReturn(WorkspaceResourceAuthorizationResult.builder().build());

        mockMvc.perform(get("/api/manage/users/{id}/workspaces", USER_ID))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/manage/users/{id}/resources", USER_ID)
                        .param("workspaceId", WORKSPACE_ID))
                .andExpect(status().isOk());
        mockMvc.perform(put("/api/manage/users/{id}/workspaces", USER_ID)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"workspaces\":[]}"))
                .andExpect(status().isOk());
        mockMvc.perform(put("/api/manage/users/{id}/resources", USER_ID)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"workspaceId\":\"workspace-1\",\"selectedResources\":{}}"))
                .andExpect(status().isOk());

        verify(accessControlService).listUserWorkspaces(USER_ID);
        verify(accessControlService).getUserResources(USER_ID, WORKSPACE_ID);
        verify(accessControlService).replaceUserWorkspaces(eq(USER_ID), any());
        verify(accessControlService).replaceUserResources(eq(USER_ID), any());
    }

    @Test
    void workspaceQuotaRoutesUseAgentCoreAccessService() throws Exception {
        when(accessControlService.getUserWorkspaceQuota(USER_ID, WORKSPACE_ID))
                .thenReturn(UserWorkspaceQuotaResult.builder().build());
        when(accessControlService.replaceUserWorkspaceQuota(eq(USER_ID), eq(WORKSPACE_ID), any()))
                .thenReturn(UserWorkspaceQuotaResult.builder().build());

        mockMvc.perform(get("/api/manage/users/{id}/workspaces/{workspaceId}/quota", USER_ID, WORKSPACE_ID))
                .andExpect(status().isOk());
        mockMvc.perform(put("/api/manage/users/{id}/workspaces/{workspaceId}/quota", USER_ID, WORKSPACE_ID)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[]}"))
                .andExpect(status().isOk());

        verify(accessControlService).getUserWorkspaceQuota(USER_ID, WORKSPACE_ID);
        verify(accessControlService).replaceUserWorkspaceQuota(eq(USER_ID), eq(WORKSPACE_ID), any());
    }

    @Test
    void basicLifecycleRoutesRemainAvailable() throws Exception {
        when(userManagerService.getUserDetail(USER_ID)).thenReturn(new UserDetailResult());
        when(userManagerService.updateUserBasic(eq(USER_ID), any(UpdateUserBasicParam.class)))
                .thenReturn(new UserDetailResult());

        mockMvc.perform(get("/api/manage/users/{id}", USER_ID)).andExpect(status().isOk());
        mockMvc.perform(patch("/api/manage/users/{id}/basic", USER_ID)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/manage/users/{id}/disable", USER_ID).with(csrf()))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/manage/users/{id}/enable", USER_ID).with(csrf()))
                .andExpect(status().isOk());
        mockMvc.perform(delete("/api/manage/users/{id}", USER_ID).with(csrf()))
                .andExpect(status().isOk());
    }

}
