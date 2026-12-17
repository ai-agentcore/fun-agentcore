package com.funagent.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;

import com.aliyun.agentcore20260804.models.ListCustomAgentsResponse;
import com.aliyun.agentcore20260804.models.ListCustomAgentsResponseBody;
import com.aliyun.agentcore20260804.models.ListExternalAgentsResponse;
import com.aliyun.agentcore20260804.models.ListExternalAgentsResponseBody;
import com.aliyun.agentcore20260804.models.ListManagedAgentsResponse;
import com.aliyun.agentcore20260804.models.ListManagedAgentsResponseBody;
import com.funagent.core.exception.BusinessException;
import com.funagent.dto.result.agentcore.agent.AgentSummaryResult;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AgentCoreAgentAggregationServiceTest {

    private AgentCoreApiService agentCoreApiService;
    private AgentCoreAgentAggregationService service;

    @BeforeEach
    void setUp() {
        agentCoreApiService = mock(AgentCoreApiService.class);
        service = new AgentCoreAgentAggregationService(agentCoreApiService);
    }

    @Test
    void listAll_exhaustsAllThreeAgentTypesAndSortsTheResult() {
        ListManagedAgentsResponse firstManaged = managed("m-3", "2026-11-03T00:00:00Z");
        firstManaged.getBody().setNextToken("managed-page-2");
        ListManagedAgentsResponse secondManaged = managed("m-0", "2026-10-31T00:00:00Z");
        doReturn(firstManaged, secondManaged)
                .when(agentCoreApiService)
                .listManagedAgents(any(), any());
        doReturn(custom("c-2", "2026-11-02T00:00:00Z"))
                .when(agentCoreApiService)
                .listCustomAgents(any(), any());
        doReturn(external("e-1", "2026-11-01T00:00:00Z"))
                .when(agentCoreApiService)
                .listExternalAgents(any(), any());

        List<AgentSummaryResult> result = service.listAll("ws-1", null);

        assertThat(result)
                .extracting(AgentSummaryResult::getAgentId)
                .containsExactly("m-3", "c-2", "e-1", "m-0");
        assertThat(result)
                .extracting(AgentSummaryResult::getType)
                .containsExactly("ManagedAgent", "CustomAgent", "ExternalAgent", "ManagedAgent");
    }

    @Test
    void listAll_canFetchOnlyTheRequestedAgentType() {
        doReturn(custom("c-1", "2026-11-01T00:00:00Z"))
                .when(agentCoreApiService)
                .listCustomAgents(any(), any());

        List<AgentSummaryResult> result = service.listAll("ws-1", "CUSTOM_AGENT");

        assertThat(result).extracting(AgentSummaryResult::getAgentId).containsExactly("c-1");
    }

    @Test
    void listAll_rejectsRepeatedUpstreamCursor() {
        ListManagedAgentsResponse repeated = managed("m-1", "2026-11-01T00:00:00Z");
        repeated.getBody().setNextToken("same-token");
        doReturn(repeated).when(agentCoreApiService).listManagedAgents(any(), any());

        assertThatThrownBy(() -> service.listAll("ws-1", "ManagedAgent"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("repeated ManagedAgent nextToken");
    }

    private static ListManagedAgentsResponse managed(String... idAndTime) {
        ListManagedAgentsResponseBody body = new ListManagedAgentsResponseBody();
        for (int i = 0; i < idAndTime.length; i += 2) {
            body.items = body.items == null ? new java.util.ArrayList<>() : body.items;
            body.items.add(new ListManagedAgentsResponseBody.ListManagedAgentsResponseBodyItems()
                    .setAgentId(idAndTime[i])
                    .setName(idAndTime[i])
                    .setStatus("Running")
                    .setUpdatedAt(idAndTime[i + 1]));
        }
        return new ListManagedAgentsResponse().setBody(body);
    }

    private static ListCustomAgentsResponse custom(String... idAndTime) {
        ListCustomAgentsResponseBody body = new ListCustomAgentsResponseBody();
        for (int i = 0; i < idAndTime.length; i += 2) {
            body.items = body.items == null ? new java.util.ArrayList<>() : body.items;
            body.items.add(new ListCustomAgentsResponseBody.ListCustomAgentsResponseBodyItems()
                    .setAgentId(idAndTime[i])
                    .setName(idAndTime[i])
                    .setStatus("Running")
                    .setUpdatedAt(idAndTime[i + 1]));
        }
        return new ListCustomAgentsResponse().setBody(body);
    }

    private static ListExternalAgentsResponse external(String... idAndTime) {
        ListExternalAgentsResponseBody body = new ListExternalAgentsResponseBody();
        for (int i = 0; i < idAndTime.length; i += 2) {
            body.items = body.items == null ? new java.util.ArrayList<>() : body.items;
            body.items.add(new ListExternalAgentsResponseBody.ListExternalAgentsResponseBodyItems()
                    .setAgentId(idAndTime[i])
                    .setName(idAndTime[i])
                    .setStatus("Running")
                    .setUpdatedAt(idAndTime[i + 1]));
        }
        return new ListExternalAgentsResponse().setBody(body);
    }
}
