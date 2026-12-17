package com.funagent.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import com.aliyun.agentcore20260804.models.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.funagent.dto.params.agentcore.mcpmarket.InstallMcpMarketItemParam;
import com.funagent.service.AgentCoreApiService;
import com.funagent.service.AgentCoreExecutionRoleService;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class McpMarketProvisioningServiceImplTest {

    private final AgentCoreApiService api = mock(AgentCoreApiService.class);
    private final AgentCoreExecutionRoleService roles = mock(AgentCoreExecutionRoleService.class);
    private final McpMarketProvisioningServiceImpl service =
            new McpMarketProvisioningServiceImpl(api, roles, new ObjectMapper());
    private static final String ROLE_SCHEMA = """
            {"properties":{"deploymentConfig":{"properties":{"runtimeConfiguration":{
              "properties":{"executionRoleArn":{"type":"string"}}}}}}}
            """;

    @Test
    void shouldDefaultKnowledgeRoleAndPreserveUserConfigurationWithoutMutatingDto() {
        stubTemplate("KNOWLEDGE_BASE", ROLE_SCHEMA);
        when(roles.resolveDefaultMcpRoleArn()).thenReturn("acs:ram::123:role/default-mcp");
        InstallMcpMarketItemParam body = body(null);

        var result = service.install("ws", "template", "1.0.1", "token", body);

        var request = capturedRequest();
        assertThat(request.getTemplateVersion()).isEqualTo("1.0.1");
        assertThat(request.getClientToken()).isEqualTo("token");
        assertThat(request.getBody().getDeploymentConfig().getRuntimeConfiguration().getExecutionRoleArn())
                .isEqualTo("acs:ram::123:role/default-mcp");
        assertThat(request.getBody().getDeploymentConfig().getRuntimeConfiguration().getEnvironmentVariables())
                .containsEntry("BAILIAN_INDEX_ID", "kb-1");
        assertThat(body.getDeploymentConfig().getRuntimeConfiguration().getExecutionRoleArn()).isNull();
        assertThat(result.getMcpServerId()).isEqualTo("mcp-1");
    }

    @Test
    void shouldPreserveExplicitRole() {
        stubTemplate("KNOWLEDGE_BASE", ROLE_SCHEMA);
        service.install("ws", "template", "1", null, body("explicit-role"));
        assertThat(capturedRequest().getBody().getDeploymentConfig().getRuntimeConfiguration().getExecutionRoleArn())
                .isEqualTo("explicit-role");
        verifyNoInteractions(roles);
    }

    @Test
    void shouldNotInjectRoleIntoTemplatesThatDoNotDeclareIt() {
        stubTemplate("KNOWLEDGE_BASE", "{\"properties\":{}}");
        service.install("ws", "template", "1", null, new InstallMcpMarketItemParam());
        assertThat(capturedRequest().getBody().getDeploymentConfig()).isNull();
        verifyNoInteractions(roles);
    }

    @Test
    void shouldNotChangeOtherTemplateScenes() {
        stubTemplate("TOOL", ROLE_SCHEMA);
        service.install("ws", "template", "1", null, new InstallMcpMarketItemParam());
        assertThat(capturedRequest().getBody().getDeploymentConfig()).isNull();
        verifyNoInteractions(roles);
    }

    private InstallMcpMarketItemParam body(String role) {
        var body = new InstallMcpMarketItemParam();
        body.setName("knowledge-connection");
        var deployment = new InstallMcpMarketItemParam.DeploymentConfig();
        var runtime = new InstallMcpMarketItemParam.DeploymentConfigRuntimeConfiguration();
        runtime.setExecutionRoleArn(role);
        runtime.setEnvironmentVariables(Map.of("BAILIAN_INDEX_ID", "kb-1"));
        deployment.setRuntimeConfiguration(runtime);
        body.setDeploymentConfig(deployment);
        return body;
    }

    private void stubTemplate(String tag, String schema) {
        when(api.getMcpMarketItem("ws", "template")).thenReturn(new GetMcpMarketItemResponse()
                .setBody(new GetMcpMarketItemResponseBody().setData(
                        new GetMcpMarketItemResponseBody.GetMcpMarketItemResponseBodyData()
                                .setOfficialTag(tag).setTemplateInputSchema(schema))));
        when(api.installMcpMarketItem(eq("ws"), eq("template"), any()))
                .thenReturn(new InstallMcpMarketItemResponse().setBody(new InstallMcpMarketItemResponseBody()
                        .setData(new InstallMcpMarketItemResponseBody.InstallMcpMarketItemResponseBodyData()
                                .setMcpServerId("mcp-1").setName("knowledge-connection"))));
    }

    private InstallMcpMarketItemRequest capturedRequest() {
        var captor = ArgumentCaptor.forClass(InstallMcpMarketItemRequest.class);
        verify(api).installMcpMarketItem(eq("ws"), eq("template"), captor.capture());
        return captor.getValue();
    }
}
