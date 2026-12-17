package com.funagent.controller.developer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.aliyun.agentcore20260804.models.ListMcpMarketItemsRequest;
import com.aliyun.agentcore20260804.models.GetMcpMarketItemResponse;
import com.aliyun.agentcore20260804.models.GetMcpMarketItemResponseBody;
import com.aliyun.agentcore20260804.models.GetMcpMarketItemResponseBody.GetMcpMarketItemResponseBodyData;
import com.aliyun.agentcore20260804.models.ListMcpMarketItemsResponse;
import com.aliyun.agentcore20260804.models.ListMcpMarketItemsResponseBody;
import com.aliyun.agentcore20260804.models.ListMcpMarketItemsResponseBody.ListMcpMarketItemsResponseBodyItems;
import com.funagent.dto.params.agentcore.mcpmarket.ListMcpMarketItemsParam;
import com.funagent.dto.params.agentcore.mcpmarket.InstallMcpMarketItemParam;
import com.funagent.dto.result.agentcore.mcpmarket.InstallMcpMarketItemResult;
import com.funagent.dto.result.agentcore.AgentCorePageResult;
import com.funagent.dto.result.agentcore.mcpmarket.McpMarketItemResult;
import com.funagent.service.AgentCoreAccessControlService;
import com.funagent.service.AgentCoreApiService;
import com.funagent.service.MemoryMcpProvisioningService;
import com.funagent.service.McpMarketProvisioningService;
import com.funagent.support.enums.AgentCoreResourceType;
import java.util.List;
import java.util.function.Supplier;
import java.util.function.Function;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class DeveloperAgentCoreMcpMarketControllerTest {

    private static final String WORKSPACE_ID = "workspace-1";

    private final AgentCoreApiService agentCoreApiService = mock(AgentCoreApiService.class);
    private final AgentCoreAccessControlService accessControlService =
            mock(AgentCoreAccessControlService.class);
    private final MemoryMcpProvisioningService memoryMcpProvisioningService =
            mock(MemoryMcpProvisioningService.class);
    private final McpMarketProvisioningService provisioningService = mock(McpMarketProvisioningService.class);
    private final DeveloperAgentCoreMcpMarketController controller =
            new DeveloperAgentCoreMcpMarketController(
                    agentCoreApiService, accessControlService, memoryMcpProvisioningService,
                    provisioningService);

    @Test
    void detail_shouldRejectUnauthorizedWorkspaceBeforeCallingSdk() {
        doThrow(new IllegalArgumentException("workspace denied"))
                .when(accessControlService).assertCurrentUserWorkspaceAccess(WORKSPACE_ID);

        assertThatThrownBy(() -> controller.getMcpMarketItem(WORKSPACE_ID, "knowledge-template"))
                .hasMessage("workspace denied");
        verifyNoInteractions(agentCoreApiService);
    }

    @Test
    @SuppressWarnings("unchecked")
    void install_shouldUseExistingCreateQuotaAndOwnershipChain() {
        InstallMcpMarketItemParam body = new InstallMcpMarketItemParam();
        body.setName("business-knowledge");
        InstallMcpMarketItemResult created = new InstallMcpMarketItemResult();
        created.setMcpServerId("mcp-1");
        created.setName(body.getName());
        when(provisioningService.install(WORKSPACE_ID, "knowledge-template", "1.0.1", "token", body))
                .thenReturn(created);
        when(accessControlService.createCurrentUserResource(eq(WORKSPACE_ID), eq(AgentCoreResourceType.MCP_SERVER), any(), any(), any()))
                .thenAnswer(invocation -> {
                    InstallMcpMarketItemResult result = ((Supplier<InstallMcpMarketItemResult>) invocation.getArgument(2)).get();
                    assertThat(((Function<InstallMcpMarketItemResult, String>) invocation.getArgument(3)).apply(result)).isEqualTo("mcp-1");
                    assertThat(((Function<InstallMcpMarketItemResult, String>) invocation.getArgument(4)).apply(result)).isEqualTo("business-knowledge");
                    return result;
                });

        assertThat(controller.installMcpMarketItem(WORKSPACE_ID, "knowledge-template", "1.0.1", "token", body))
                .isSameAs(created);
        verify(provisioningService).install(WORKSPACE_ID, "knowledge-template", "1.0.1", "token", body);
    }

    @Test
    void detail_shouldCheckWorkspaceAccessAndReturnInstallSchema() {
        when(agentCoreApiService.getMcpMarketItem(WORKSPACE_ID, "knowledge-template"))
                .thenReturn(new GetMcpMarketItemResponse().setBody(new GetMcpMarketItemResponseBody()
                        .setData(new GetMcpMarketItemResponseBodyData()
                                .setMarketItemId("knowledge-template")
                                .setOfficialTag("KNOWLEDGE_BASE")
                                .setTemplateInputSchema("{\"type\":\"object\"}"))));

        McpMarketItemResult result = controller.getMcpMarketItem(WORKSPACE_ID, "knowledge-template");

        assertThat(result.getTemplateInputSchema()).isEqualTo("{\"type\":\"object\"}");
        verify(accessControlService).assertCurrentUserWorkspaceAccess(WORKSPACE_ID);
    }

    @Test
    void list_shouldCheckWorkspaceAccessAndKeepMemoryTemplateSchema() {
        when(agentCoreApiService.listMcpMarketItems(
                        eq(WORKSPACE_ID), any(ListMcpMarketItemsRequest.class)))
                .thenReturn(new ListMcpMarketItemsResponse()
                        .setBody(new ListMcpMarketItemsResponseBody()
                                .setItems(List.of(new ListMcpMarketItemsResponseBodyItems()
                                        .setMarketItemId("memory-template")
                                        .setName("Memory MCP")
                                        .setOfficialTag("MEMORY")
                                        .setTemplateVersion("1.0.0")
                                        .setTemplateInputSchema("{\"type\":\"object\"}")))
                                .setMaxResults(100)
                                .setTotalCount(1L)));

        ListMcpMarketItemsParam param = new ListMcpMarketItemsParam();
        param.setOfficialTag("MEMORY");
        param.setMaxResults(100);

        AgentCorePageResult<McpMarketItemResult> result =
                controller.listMcpMarketItems(WORKSPACE_ID, param);

        assertThat(result.getItems()).hasSize(1);
        assertThat(result.getItems().get(0).getMarketItemId()).isEqualTo("memory-template");
        assertThat(result.getItems().get(0).getTemplateInputSchema())
                .isEqualTo("{\"type\":\"object\"}");
        verify(accessControlService).assertCurrentUserWorkspaceAccess(WORKSPACE_ID);

        ArgumentCaptor<ListMcpMarketItemsRequest> requestCaptor =
                ArgumentCaptor.forClass(ListMcpMarketItemsRequest.class);
        verify(agentCoreApiService)
                .listMcpMarketItems(eq(WORKSPACE_ID), requestCaptor.capture());
        assertThat(requestCaptor.getValue().getOfficialTag()).isEqualTo("MEMORY");
        assertThat(requestCaptor.getValue().getMaxResults()).isEqualTo(100);
    }

    @Test
    void configuredMemoryTemplate_shouldUseSameResolverAsProvisioning() {
        McpMarketItemResult template = new McpMarketItemResult();
        template.setMarketItemId("memory-template");
        template.setOfficialTag("MEMORY");
        template.setTemplateVersion("1.0.0");
        when(memoryMcpProvisioningService.getTemplate(WORKSPACE_ID)).thenReturn(template);

        McpMarketItemResult result = controller.getConfiguredMemoryMcpTemplate(WORKSPACE_ID);

        assertThat(result.getMarketItemId()).isEqualTo("memory-template");
        assertThat(result.getOfficialTag()).isEqualTo("MEMORY");
        verify(accessControlService).assertCurrentUserWorkspaceAccess(WORKSPACE_ID);
        verify(memoryMcpProvisioningService).getTemplate(WORKSPACE_ID);
    }
}
