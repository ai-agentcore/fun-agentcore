package com.funagent.controller.developer;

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
import com.funagent.service.AgentCoreAccessControlService;
import com.funagent.service.AgentCoreApiService;
import com.funagent.support.enums.AgentCoreResourceType;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class DeveloperAgentCoreKnowledgeBaseConnectionControllerTest {

    private static final String WORKSPACE_ID = "workspace-1";

    private final AgentCoreApiService agentCoreApiService = mock(AgentCoreApiService.class);
    private final AgentCoreAccessControlService accessControlService =
            mock(AgentCoreAccessControlService.class);
    private final DeveloperAgentCoreKnowledgeBaseConnectionController controller =
            new DeveloperAgentCoreKnowledgeBaseConnectionController(
                    agentCoreApiService, accessControlService);

    @Test
    void list_shouldForceKnowledgeBaseFilterAndApplyMcpPermission() {
        when(accessControlService.hasCurrentUserAllResourceAccess(WORKSPACE_ID))
                .thenReturn(false);
        when(accessControlService.getCurrentUserEffectiveResourceIds(
                        WORKSPACE_ID, AgentCoreResourceType.MCP_SERVER))
                .thenReturn(Set.of("mcp-allowed"));
        when(agentCoreApiService.listMcps(eq(WORKSPACE_ID), any(ListMcpsRequest.class)))
                .thenReturn(new ListMcpsResponse()
                        .setBody(new ListMcpsResponseBody()
                                .setItems(List.of(
                                        new ListMcpsResponseBodyItems()
                                                .setMcpServerId("mcp-allowed")
                                                .setName("knowledge-a")
                                                .setOfficialTag("KNOWLEDGE_BASE")
                                                .setUsageActive(true),
                                        new ListMcpsResponseBodyItems()
                                                .setMcpServerId("mcp-denied")
                                                .setName("knowledge-b")
                                                .setOfficialTag("KNOWLEDGE_BASE")
                                                .setUsageActive(true)))
                                .setMaxResults(20)
                                .setNextToken("next-page")
                                .setTotalCount(2L)));

        ListKnowledgeBaseConnectionsParam param = new ListKnowledgeBaseConnectionsParam();
        param.setMaxResults(20);
        param.setName("knowledge");
        AgentCorePageResult<KnowledgeBaseConnectionResult> result =
                controller.listKnowledgeBaseConnections(WORKSPACE_ID, param);

        assertThat(result.getItems())
                .extracting(KnowledgeBaseConnectionResult::getMcpServerId)
                .containsExactly("mcp-allowed");
        assertThat(result.getNextToken()).isEqualTo("next-page");
        assertThat(result.getTotalCount()).isNull();

        ArgumentCaptor<ListMcpsRequest> requestCaptor =
                ArgumentCaptor.forClass(ListMcpsRequest.class);
        verify(agentCoreApiService).listMcps(eq(WORKSPACE_ID), requestCaptor.capture());
        assertThat(requestCaptor.getValue().getOfficialTag()).isEqualTo("KNOWLEDGE_BASE");
        assertThat(requestCaptor.getValue().getUsageActive()).isTrue();
        assertThat(requestCaptor.getValue().getName()).isEqualTo("knowledge");
        verify(accessControlService).getCurrentUserEffectiveResourceIds(
                WORKSPACE_ID, AgentCoreResourceType.MCP_SERVER);
    }
}
