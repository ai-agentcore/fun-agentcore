package com.funagent.controller.developer;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.aliyun.agentcore20260804.models.GetWorkspaceResponse;
import com.aliyun.agentcore20260804.models.GetWorkspaceResponseBody;
import com.funagent.core.advice.ExceptionAdvice;
import com.funagent.core.advice.ResponseWrapAdvice;
import com.funagent.core.exception.BusinessException;
import com.funagent.core.exception.ErrorCode;
import com.funagent.dto.result.agentcore.access.WorkspaceGrantResult;
import com.funagent.dto.result.agentcore.access.UserWorkspaceQuotaResult;
import com.funagent.service.AgentCoreAccessControlService;
import com.funagent.service.AgentCoreApiService;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.web.accept.ContentNegotiationManagerFactoryBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class DeveloperAgentCoreWorkspaceControllerTest {
    private final AgentCoreAccessControlService access = mock(AgentCoreAccessControlService.class);
    private final AgentCoreApiService api = mock(AgentCoreApiService.class);
    private MockMvc mvc;

    @BeforeEach
    void setup() {
        var negotiation = new ContentNegotiationManagerFactoryBean();
        negotiation.setDefaultContentType(MediaType.APPLICATION_JSON);
        negotiation.afterPropertiesSet();
        mvc = MockMvcBuilders.standaloneSetup(new DeveloperAgentCoreWorkspaceController(access, api))
                .setControllerAdvice(new ResponseWrapAdvice(), new ExceptionAdvice())
                .setContentNegotiationManager(negotiation.getObject()).build();
    }

    @Test
    void workspaceGrantListUsesOnlyLocalAuthorizationAndDoesNotAddCloudMetadata() throws Exception {
        when(access.listCurrentUserWorkspaces()).thenReturn(List.of(
                WorkspaceGrantResult.builder().workspaceId("ws-1").workspaceName("local").build()));
        mvc.perform(get("/developer/workspaces"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].workspaceId").value("ws-1"))
                .andExpect(jsonPath("$.data[0].networkConfiguration").doesNotExist());
        verify(access).listCurrentUserWorkspaces();
        verifyNoInteractions(api);
    }

    @Test
    void detailChecksWorkspaceAuthorizationBeforeCallingGetWorkspaceAndReturnsOwnedDto() throws Exception {
        when(api.getWorkspace("ws-1")).thenReturn(response(Map.of(
                "workspaceId", "ws-1", "name", "workspace", "bucketName", "example-bucket",
                "networkConfiguration", Map.of("privateIngressEnabled", true, "publicEgressEnabled", false,
                        "vpc", Map.of("enabled", true, "vpcId", "vpc-1", "vSwitchIds", List.of("vsw-1"))))));
        mvc.perform(get("/developer/workspaces/ws-1"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.data.workspaceId").value("ws-1"))
                .andExpect(jsonPath("$.data.bucketName").value("example-bucket"))
                .andExpect(jsonPath("$.data.networkConfiguration.privateIngressEnabled").value(true))
                .andExpect(jsonPath("$.data.networkConfiguration.publicEgressEnabled").value(false))
                .andExpect(jsonPath("$.data.networkConfiguration.vpc.enabled").value(true))
                .andExpect(jsonPath("$.data.networkConfiguration.vpc.vSwitchIds[0]").value("vsw-1"));
        var order = inOrder(access, api);
        order.verify(access).assertCurrentUserWorkspaceAccess("ws-1");
        order.verify(api).getWorkspace("ws-1");
        verify(api, never()).listWorkspaces(any());
    }

    @Test
    void deniedWorkspaceDoesNotReachTheCloudSdk() throws Exception {
        doThrow(new BusinessException(ErrorCode.FORBIDDEN, "workspace access denied"))
                .when(access).assertCurrentUserWorkspaceAccess("denied");
        mvc.perform(get("/developer/workspaces/denied")).andExpect(status().isForbidden());
        verifyNoInteractions(api);
    }

    @Test
    void cloudDetailFailureDoesNotPreventSubsequentLocalGrantLookup() throws Exception {
        when(api.getWorkspace("ws-1")).thenThrow(new BusinessException(ErrorCode.INTERNAL_ERROR, "temporary cloud failure"));
        mvc.perform(get("/developer/workspaces/ws-1")).andExpect(status().isInternalServerError());
        when(access.listCurrentUserWorkspaces()).thenReturn(List.of(WorkspaceGrantResult.builder().workspaceId("ws-1").build()));
        mvc.perform(get("/developer/workspaces"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data[0].workspaceId").value("ws-1"));
        verify(api, times(1)).getWorkspace("ws-1");
        verify(api, never()).listWorkspaces(any());
    }

    @Test
    void successfulDetailMayHaveNoVpcConfiguration() throws Exception {
        when(api.getWorkspace("ws-1")).thenReturn(response(Map.of("workspaceId", "ws-1")));
        mvc.perform(get("/developer/workspaces/ws-1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.workspaceId").value("ws-1"))
                .andExpect(jsonPath("$.data.networkConfiguration").doesNotExist());
    }

    @Test
    void missingOrMismatchedCloudDataIsNotReturnedAsASuccessfulWorkspaceDetail() throws Exception {
        when(api.getWorkspace("ws-1"))
                .thenReturn(new GetWorkspaceResponse().setBody(new GetWorkspaceResponseBody()))
                .thenReturn(response(Map.of("workspaceId", "other")));
        mvc.perform(get("/developer/workspaces/ws-1")).andExpect(status().isInternalServerError());
        mvc.perform(get("/developer/workspaces/ws-1")).andExpect(status().isInternalServerError());
    }

    @Test
    void quotaRouteContinuesToDelegateOnlyToLocalAccessControl() throws Exception {
        when(access.getCurrentUserWorkspaceQuota("ws-1"))
                .thenReturn(UserWorkspaceQuotaResult.builder().workspaceId("ws-1").build());
        mvc.perform(get("/developer/workspaces/ws-1/quota"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.workspaceId").value("ws-1"));
        verify(access).getCurrentUserWorkspaceQuota("ws-1");
        verifyNoInteractions(api);
    }

    private static GetWorkspaceResponse response(Map<String, ?> data) throws Exception {
        return new GetWorkspaceResponse().setBody(GetWorkspaceResponseBody.build(Map.of("data", data)));
    }
}
