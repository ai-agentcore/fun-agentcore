package com.funagent.controller.developer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import com.aliyun.agentcore20260804.models.ListServiceEndpointsRequest;
import com.aliyun.agentcore20260804.models.ListServiceEndpointsResponse;
import com.aliyun.agentcore20260804.models.ListServiceEndpointsResponseBody;
import com.aliyun.agentcore20260804.models.ListServiceEndpointsResponseBody.ListServiceEndpointsResponseBodyItems;
import com.aliyun.agentcore20260804.models.ListServiceEndpointsResponseBody.ListServiceEndpointsResponseBodyItemsAccessUrls;
import com.aliyun.agentcore20260804.models.ListServiceEndpointsResponseBody.ListServiceEndpointsResponseBodyItemsTarget;
import com.funagent.core.exception.BusinessException;
import com.funagent.core.exception.ErrorCode;
import com.funagent.dto.params.agentcore.endpoint.ListServiceEndpointsParam;
import com.funagent.service.AgentCoreAccessControlService;
import com.funagent.service.AgentCoreApiService;
import com.funagent.support.enums.AgentCoreResourceType;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;
import org.mockito.ArgumentCaptor;

class DeveloperAgentCoreServiceEndpointControllerTest {

    private final AgentCoreApiService api = mock(AgentCoreApiService.class);
    private final AgentCoreAccessControlService access = mock(AgentCoreAccessControlService.class);
    private final DeveloperAgentCoreServiceEndpointController controller =
            new DeveloperAgentCoreServiceEndpointController(api, access);

    @TestFactory
    Stream<DynamicTest> agentGrantAllowsOnlyItsOwnEndpointMetadataForAllAgentTypes() {
        return Stream.of(AgentCoreResourceType.MANAGED_AGENT, AgentCoreResourceType.CUSTOM_AGENT,
                AgentCoreResourceType.EXTERNAL_AGENT).map(type -> DynamicTest.dynamicTest(type.name(), () -> {
                    reset(api, access);
                    when(access.getCurrentUserEffectiveResourceIds("ws-1", type)).thenReturn(Set.of("agent-1"));
                    stubEndpoints("agent-1", "agent-other");
                    ListServiceEndpointsParam param = new ListServiceEndpointsParam();
                    param.setAgentId("agent-1");
                    param.setMaxResults(100);
                    param.setNextToken("page-2");

                    var result = controller.listServiceEndpoints("ws-1", param);

                    assertThat(result.getItems()).extracting(item -> item.getServiceEndpointId())
                            .containsExactly("endpoint-agent-1");
                    assertThat(result.getItems().get(0).getAccessUrls().get(0).getUrl())
                            .isEqualTo("https://agent-1.example.com");
                    assertThat(result.getTotalCount()).isNull();
                    ArgumentCaptor<ListServiceEndpointsRequest> request = ArgumentCaptor.forClass(ListServiceEndpointsRequest.class);
                    verify(api).listServiceEndpoints(eq("ws-1"), request.capture());
                    assertThat(request.getValue().getAgentId()).isEqualTo("agent-1");
                    assertThat(request.getValue().getMaxResults()).isEqualTo(100);
                    assertThat(request.getValue().getNextToken()).isEqualTo("page-2");
                    verifyNoMoreInteractions(api); // Endpoint credentials are never requested for this view.
                }));
    }

    @Test
    void unfilteredListStillRequiresEndpointResourceGrants() {
        when(access.getCurrentUserEffectiveResourceIds("ws-1", AgentCoreResourceType.MANAGED_AGENT))
                .thenReturn(Set.of("agent-1"));
        when(access.getCurrentUserEffectiveResourceIds("ws-1", AgentCoreResourceType.SERVICE_ENDPOINT))
                .thenReturn(Set.of("endpoint-agent-other"));
        stubEndpoints("agent-1", "agent-other");

        var result = controller.listServiceEndpoints("ws-1", new ListServiceEndpointsParam());

        assertThat(result.getItems()).extracting(item -> item.getServiceEndpointId())
                .containsExactly("endpoint-agent-other");
    }

    @Test
    void grantForAnotherAgentDoesNotExposeTheRequestedAgentEndpoint() {
        when(access.getCurrentUserEffectiveResourceIds("ws-1", AgentCoreResourceType.CUSTOM_AGENT))
                .thenReturn(Set.of("agent-other"));
        stubEndpoints("agent-1");
        var param = new ListServiceEndpointsParam();
        param.setAgentId("agent-1");

        assertThat(controller.listServiceEndpoints("ws-1", param).getItems()).isEmpty();
    }

    @Test
    void explicitEndpointGrantRemainsValidWithoutAnAgentGrant() {
        when(access.getCurrentUserEffectiveResourceIds("ws-1", AgentCoreResourceType.SERVICE_ENDPOINT))
                .thenReturn(Set.of("endpoint-agent-1"));
        stubEndpoints("agent-1");
        var param = new ListServiceEndpointsParam();
        param.setAgentId("agent-1");

        assertThat(controller.listServiceEndpoints("ws-1", param).getItems()).hasSize(1);
    }

    @Test
    void workspaceDenialStopsTheSdkQuery() {
        when(access.hasCurrentUserAllResourceAccess("ws-denied"))
                .thenThrow(new BusinessException(ErrorCode.FORBIDDEN, "workspace denied"));

        assertThatThrownBy(() -> controller.listServiceEndpoints("ws-denied", new ListServiceEndpointsParam()))
                .isInstanceOf(BusinessException.class);
        verifyNoInteractions(api);
    }

    @Test
    void allAccessStillKeepsTheAgentFilter() {
        when(access.hasCurrentUserAllResourceAccess("ws-1")).thenReturn(true);
        stubEndpoints("agent-1", "agent-other");
        var param = new ListServiceEndpointsParam();
        param.setAgentId("agent-1");

        assertThat(controller.listServiceEndpoints("ws-1", param).getItems())
                .extracting(item -> item.getServiceEndpointId()).containsExactly("endpoint-agent-1");
    }

    private void stubEndpoints(String... agents) {
        var items = java.util.Arrays.stream(agents).map(agent -> new ListServiceEndpointsResponseBodyItems()
                .setServiceEndpointId("endpoint-" + agent)
                .setTarget(new ListServiceEndpointsResponseBodyItemsTarget().setAgentId(agent))
                .setAccessUrls(List.of(new ListServiceEndpointsResponseBodyItemsAccessUrls()
                        .setUrl("https://" + agent + ".example.com")))).toList();
        when(api.listServiceEndpoints(eq("ws-1"), any())).thenReturn(new ListServiceEndpointsResponse()
                .setBody(new ListServiceEndpointsResponseBody().setItems(items).setMaxResults(100)
                        .setTotalCount((long) items.size())));
    }
}
