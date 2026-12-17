package com.funagent.controller.admin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.aliyun.agentcore20260804.models.ListMcpsRequest;
import com.aliyun.agentcore20260804.models.ListMcpsResponse;
import com.aliyun.agentcore20260804.models.ListMcpsResponseBody;
import com.aliyun.agentcore20260804.models.ListMcpsResponseBody.ListMcpsResponseBodyItems;
import com.funagent.dto.params.agentcore.ListKnowledgeBaseConnectionsParam;
import com.funagent.dto.result.agentcore.AgentCorePageResult;
import com.funagent.dto.result.agentcore.KnowledgeBaseConnectionResult;
import com.funagent.service.AgentCoreAgentAggregationService;
import com.funagent.service.AgentCoreApiService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class ManageResourceControllerKnowledgeBaseTest {

    private static final String WORKSPACE_ID = "workspace-1";

    private final AgentCoreApiService agentCoreApiService = mock(AgentCoreApiService.class);
    private final ManageResourceController controller = new ManageResourceController(
            agentCoreApiService, new AgentCoreAgentAggregationService(agentCoreApiService));

    @Test
    void list_shouldExposeStableKnowledgeBaseConnectionView() {
        when(agentCoreApiService.listMcps(eq(WORKSPACE_ID), any(ListMcpsRequest.class)))
                .thenReturn(new ListMcpsResponse()
                        .setBody(new ListMcpsResponseBody()
                                .setItems(List.of(new ListMcpsResponseBodyItems()
                                        .setMcpServerId("mcp-1")
                                        .setName("knowledge-a")
                                        .setOfficialTag("KNOWLEDGE_BASE")
                                        .setUsageActive(true)))
                                .setMaxResults(10)
                                .setTotalCount(1L)));

        AgentCorePageResult<KnowledgeBaseConnectionResult> result =
                controller.listKnowledgeBaseConnections(
                        WORKSPACE_ID, new ListKnowledgeBaseConnectionsParam());

        assertThat(result.getItems())
                .extracting(KnowledgeBaseConnectionResult::getMcpServerId)
                .containsExactly("mcp-1");
        assertThat(result.getTotalCount()).isEqualTo(1L);

        ArgumentCaptor<ListMcpsRequest> requestCaptor =
                ArgumentCaptor.forClass(ListMcpsRequest.class);
        verify(agentCoreApiService).listMcps(eq(WORKSPACE_ID), requestCaptor.capture());
        assertThat(requestCaptor.getValue().getOfficialTag()).isEqualTo("KNOWLEDGE_BASE");
        assertThat(requestCaptor.getValue().getUsageActive()).isTrue();
    }
}
