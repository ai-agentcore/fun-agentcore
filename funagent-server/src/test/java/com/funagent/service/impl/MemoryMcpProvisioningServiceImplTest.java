package com.funagent.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.aliyun.agentcore20260804.models.GetMcpMarketItemResponse;
import com.aliyun.agentcore20260804.models.GetMcpMarketItemResponseBody;
import com.aliyun.agentcore20260804.models.GetMcpMarketItemResponseBody.GetMcpMarketItemResponseBodyData;
import com.aliyun.agentcore20260804.models.InstallMcpMarketItemRequest;
import com.aliyun.agentcore20260804.models.InstallMcpMarketItemResponse;
import com.aliyun.agentcore20260804.models.InstallMcpMarketItemResponseBody;
import com.aliyun.agentcore20260804.models.InstallMcpMarketItemResponseBody.InstallMcpMarketItemResponseBodyData;
import com.funagent.config.AgentCoreProperties;
import com.funagent.dto.result.agentcore.mcpmarket.InstallMcpMarketItemResult;
import com.funagent.entity.WebProperties;
import com.funagent.repository.WebPropertiesRepository;
import com.funagent.service.AgentCoreApiService;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class MemoryMcpProvisioningServiceImplTest {

    private final AgentCoreApiService agentCoreApiService = mock(AgentCoreApiService.class);
    private final AgentCoreProperties properties = new AgentCoreProperties();
    private final WebPropertiesRepository webPropertiesRepository =
            mock(WebPropertiesRepository.class);
    private final MemoryMcpProvisioningServiceImpl service =
            new MemoryMcpProvisioningServiceImpl(
                    agentCoreApiService, properties, webPropertiesRepository);

    @Test
    void template_shouldChooseCurrentRegionInsteadOfAnotherRegionsTemplate() {
        properties.setMemoryMcpMarketItemIds(Map.of(
                "cn-hangzhou", "hangzhou-memory-template",
                "cn-beijing", "beijing-memory-template"));
        when(webPropertiesRepository.findById("regionId"))
                .thenReturn(Optional.of(WebProperties.builder().proV(" cn-beijing ").build()));
        stubTemplate("beijing-memory-template");

        assertThat(service.getTemplate("workspace-1").getMarketItemId())
                .isEqualTo("beijing-memory-template");
        verify(agentCoreApiService).getMcpMarketItem("workspace-1", "beijing-memory-template");
    }

    @Test
    void template_shouldPreferExplicitDeploymentOverride() {
        properties.setMemoryMcpMarketItemId(" override-template ");
        properties.setMemoryMcpMarketItemIds(Map.of("cn-hangzhou", "hangzhou-template"));
        stubTemplate("override-template");

        assertThat(service.getTemplate("workspace-1").getMarketItemId()).isEqualTo("override-template");
    }

    @Test
    void template_shouldFailClearlyForUnconfiguredRegionWithoutQueryingCloud() {
        properties.setMemoryMcpMarketItemIds(Map.of("cn-hangzhou", "hangzhou-template"));
        when(webPropertiesRepository.findById("regionId"))
                .thenReturn(Optional.of(WebProperties.builder().proV("unconfigured-region").build()));

        assertThatThrownBy(() -> service.getTemplate("workspace-1"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("unconfigured-region")
                .hasMessageContaining("尚未配置");
        verifyNoInteractions(agentCoreApiService);
    }

    @Test
    void start_shouldInstallRegionalTemplateWithTheSameRuntimeRegion() {
        properties.setMemoryMcpMarketItemIds(Map.of("cn-beijing", "beijing-template"));
        when(webPropertiesRepository.findById("regionId"))
                .thenReturn(Optional.of(WebProperties.builder().proV("cn-beijing").build()));
        stubTemplate("beijing-template");
        when(agentCoreApiService.installMcpMarketItem(
                        eq("workspace-1"), eq("beijing-template"), any(InstallMcpMarketItemRequest.class)))
                .thenReturn(new InstallMcpMarketItemResponse()
                        .setBody(new InstallMcpMarketItemResponseBody()
                                .setData(new InstallMcpMarketItemResponseBodyData()
                                        .setMcpServerId("mcp-1")
                                        .setName("memory-a"))));

        service.start("workspace-1", "memory-a", "client-token");

        ArgumentCaptor<InstallMcpMarketItemRequest> captor =
                ArgumentCaptor.forClass(InstallMcpMarketItemRequest.class);
        verify(agentCoreApiService)
                .installMcpMarketItem(eq("workspace-1"), eq("beijing-template"), captor.capture());
        assertThat(captor.getValue().getBody().getDeploymentConfig()
                        .getRuntimeConfiguration().getEnvironmentVariables())
                .containsEntry("AGENTCORE_REGION", "cn-beijing");
    }

    private void stubTemplate(String templateId) {
        when(agentCoreApiService.getMcpMarketItem("workspace-1", templateId))
                .thenReturn(new GetMcpMarketItemResponse()
                        .setBody(new GetMcpMarketItemResponseBody()
                                .setData(new GetMcpMarketItemResponseBodyData()
                                        .setMarketItemId(templateId)
                                        .setOfficialTag("MEMORY")
                                        .setTemplateVersion("1.0.0"))));
    }

    @Test
    void start_shouldBuildOfficialMemoryRequestWithBackendManagedRole() {
        properties.setMemoryMcpMarketItemId("memory-template");
        when(webPropertiesRepository.findById("ALIYUN_UID"))
                .thenReturn(Optional.of(WebProperties.builder().proV("123456789").build()));
        when(webPropertiesRepository.findById("regionId"))
                .thenReturn(Optional.of(WebProperties.builder().proV("cn-hangzhou").build()));
        when(agentCoreApiService.getMcpMarketItem("workspace-1", "memory-template"))
                .thenReturn(new GetMcpMarketItemResponse()
                        .setBody(new GetMcpMarketItemResponseBody()
                                .setData(new GetMcpMarketItemResponseBodyData()
                                        .setMarketItemId("memory-template")
                                        .setOfficialTag("MEMORY")
                                        .setTemplateVersion("1.0.0")
                                        .setTemplateInputSchema(
                                                "{\"executionRoleArn\":{},\"networkConfiguration\":{}}"))));
        when(agentCoreApiService.installMcpMarketItem(
                        eq("workspace-1"),
                        eq("memory-template"),
                        any(InstallMcpMarketItemRequest.class)))
                .thenReturn(new InstallMcpMarketItemResponse()
                        .setBody(new InstallMcpMarketItemResponseBody()
                                .setData(new InstallMcpMarketItemResponseBodyData()
                                        .setMcpServerId("mcp-1")
                                        .setName("memory-a"))));

        InstallMcpMarketItemResult result =
                service.start("workspace-1", "memory-a", "client-token");

        assertThat(result.getMcpServerId()).isEqualTo("mcp-1");
        ArgumentCaptor<InstallMcpMarketItemRequest> captor =
                ArgumentCaptor.forClass(InstallMcpMarketItemRequest.class);
        verify(agentCoreApiService)
                .installMcpMarketItem(
                        eq("workspace-1"), eq("memory-template"), captor.capture());
        InstallMcpMarketItemRequest request = captor.getValue();
        assertThat(request.getTemplateVersion()).isEqualTo("1.0.0");
        assertThat(request.getClientToken()).isEqualTo("client-token");
        assertThat(request.getBody().getCustomTags()).containsExactly("memory-a");
        assertThat(request.getBody()
                        .getDeploymentConfig()
                        .getRuntimeConfiguration()
                        .getExecutionRoleArn())
                .isEqualTo(
                        "acs:ram::123456789:role/AliyunAgentCoreMcpServerDefaultRole");
        assertThat(request.getBody()
                        .getDeploymentConfig()
                        .getRuntimeConfiguration()
                        .getEnvironmentVariables())
                .containsEntry("MEMORY_STORE_NAME", "memory-a")
                .containsEntry("AGENTCORE_WORKSPACE_ID", "workspace-1")
                .containsEntry("AGENTCORE_REGION", "cn-hangzhou");
        assertThat(request.getBody()
                        .getDeploymentConfig()
                        .getNetworkConfiguration()
                        .getNetworkMode())
                .isEqualTo("PUBLIC");
    }
}
