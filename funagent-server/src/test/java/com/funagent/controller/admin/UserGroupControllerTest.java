package com.funagent.controller.admin;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.funagent.config.WebMvcConfig;
import com.funagent.dto.params.usergroup.CreateUserGroupParam;
import com.funagent.dto.params.usergroup.UpdateUserGroupBasicParam;
import com.funagent.dto.result.agentcore.access.WorkspaceGroupQuotaResult;
import com.funagent.dto.result.agentcore.access.WorkspaceResourceAuthorizationResult;
import com.funagent.dto.result.common.PageResult;
import com.funagent.dto.result.usergroup.UserGroupListItemResult;
import com.funagent.dto.result.usergroup.UserGroupResult;
import com.funagent.service.AgentCoreAccessControlService;
import com.funagent.service.UserGroupService;
import java.util.Collections;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.test.web.servlet.MockMvc;

@ExtendWith(SpringExtension.class)
@WebMvcTest(UserGroupController.class)
@Import({WebMvcConfig.class, UserGroupController.class})
@WithMockUser(roles = "ADMIN")
class UserGroupControllerTest {

    private static final String GROUP_ID = "group-1";
    private static final String WORKSPACE_ID = "workspace-1";

    @Autowired private MockMvc mockMvc;

    @MockBean private UserGroupService userGroupService;
    @MockBean private AgentCoreAccessControlService accessControlService;

    @Test
    void basicGroupRoutesRemainAvailable() throws Exception {
        when(userGroupService.createUserGroup(any(CreateUserGroupParam.class)))
                .thenReturn(new UserGroupResult());
        when(userGroupService.listUserGroups(any(), any(Pageable.class)))
                .thenReturn(PageResult.<UserGroupListItemResult>empty(1, 10));
        when(userGroupService.getUserGroup(GROUP_ID)).thenReturn(new UserGroupResult());
        when(userGroupService.updateUserGroupBasic(eq(GROUP_ID), any(UpdateUserGroupBasicParam.class)))
                .thenReturn(new UserGroupResult());

        mockMvc.perform(post("/api/user-groups")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Group 1\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/user-groups").param("page", "0").param("size", "10"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/user-groups/{id}", GROUP_ID)).andExpect(status().isOk());
        mockMvc.perform(put("/api/user-groups/{id}/basic", GROUP_ID)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"New name\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(delete("/api/user-groups/{id}", GROUP_ID).with(csrf()))
                .andExpect(status().isOk());

        verify(userGroupService).deleteUserGroup(GROUP_ID);
    }

    @Test
    void workspaceAndResourceRoutesUseAgentCoreAccessService() throws Exception {
        when(accessControlService.listUserGroupWorkspaces(GROUP_ID)).thenReturn(Collections.emptyList());
        when(accessControlService.getUserGroupResources(GROUP_ID, WORKSPACE_ID))
                .thenReturn(WorkspaceResourceAuthorizationResult.builder().build());

        mockMvc.perform(get("/api/user-groups/{id}/workspaces", GROUP_ID))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/user-groups/{id}/resources", GROUP_ID)
                        .param("workspaceId", WORKSPACE_ID))
                .andExpect(status().isOk());
        mockMvc.perform(put("/api/user-groups/{id}/workspaces", GROUP_ID)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"workspaces\":[]}"))
                .andExpect(status().isOk());
        mockMvc.perform(put("/api/user-groups/{id}/resources", GROUP_ID)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"workspaceId\":\"workspace-1\",\"selectedResources\":{}}"))
                .andExpect(status().isOk());

        verify(accessControlService).replaceUserGroupWorkspaces(eq(GROUP_ID), any());
        verify(accessControlService).replaceUserGroupResources(eq(GROUP_ID), any());
    }

    @Test
    void workspaceQuotaRoutesUseAgentCoreAccessService() throws Exception {
        when(accessControlService.getUserGroupWorkspaceQuota(GROUP_ID, WORKSPACE_ID))
                .thenReturn(WorkspaceGroupQuotaResult.builder().build());
        when(accessControlService.replaceUserGroupWorkspaceQuota(eq(GROUP_ID), eq(WORKSPACE_ID), any()))
                .thenReturn(WorkspaceGroupQuotaResult.builder().build());

        mockMvc.perform(get("/api/user-groups/{id}/workspaces/{workspaceId}/quota", GROUP_ID, WORKSPACE_ID))
                .andExpect(status().isOk());
        mockMvc.perform(put("/api/user-groups/{id}/workspaces/{workspaceId}/quota", GROUP_ID, WORKSPACE_ID)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[]}"))
                .andExpect(status().isOk());

        verify(accessControlService).getUserGroupWorkspaceQuota(GROUP_ID, WORKSPACE_ID);
        verify(accessControlService).replaceUserGroupWorkspaceQuota(eq(GROUP_ID), eq(WORKSPACE_ID), any());
    }

}
