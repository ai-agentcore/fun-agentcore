package com.funagent.service.impl;

import com.aliyun.agentcore20260804.models.InstallMcpMarketItemRequest;
import com.aliyun.agentcore20260804.models.InstallMcpMarketItemRequest.InstallMcpMarketItemRequestBodyDeploymentConfig;
import com.aliyun.agentcore20260804.models.InstallMcpMarketItemRequest.InstallMcpMarketItemRequestBodyDeploymentConfigRuntimeConfiguration;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.funagent.dto.params.agentcore.mcpmarket.InstallMcpMarketItemParam;
import com.funagent.dto.result.agentcore.mcpmarket.InstallMcpMarketItemResult;
import com.funagent.dto.result.agentcore.mcpmarket.McpMarketItemResult;
import com.funagent.mapper.agentcore.AgentCoreDtoMapper;
import com.funagent.service.AgentCoreApiService;
import com.funagent.service.AgentCoreExecutionRoleService;
import com.funagent.service.McpMarketProvisioningService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/** Applies deployment-managed defaults without exposing infrastructure fields to ordinary users. */
@Service
@RequiredArgsConstructor
public class McpMarketProvisioningServiceImpl implements McpMarketProvisioningService {

    private final AgentCoreApiService agentCoreApiService;
    private final AgentCoreExecutionRoleService executionRoleService;
    private final ObjectMapper objectMapper;

    @Override
    public InstallMcpMarketItemResult install(String workspaceId, String marketItemId,
            String templateVersion, String clientToken, InstallMcpMarketItemParam body) {
        McpMarketItemResult template = AgentCoreDtoMapper.result(
                agentCoreApiService.getMcpMarketItem(workspaceId, marketItemId),
                McpMarketItemResult.class);
        InstallMcpMarketItemRequest request = AgentCoreDtoMapper.toSdk(body, templateVersion, clientToken);
        if ("KNOWLEDGE_BASE".equals(template.getOfficialTag()) && declaresExecutionRole(template)) {
            var deployment = request.getBody().getDeploymentConfig();
            if (deployment == null) {
                deployment = new InstallMcpMarketItemRequestBodyDeploymentConfig();
                request.getBody().setDeploymentConfig(deployment);
            }
            var runtime = deployment.getRuntimeConfiguration();
            if (runtime == null) {
                runtime = new InstallMcpMarketItemRequestBodyDeploymentConfigRuntimeConfiguration();
                deployment.setRuntimeConfiguration(runtime);
            }
            if (!StringUtils.hasText(runtime.getExecutionRoleArn())) {
                runtime.setExecutionRoleArn(executionRoleService.resolveDefaultMcpRoleArn());
            }
        }
        return AgentCoreDtoMapper.result(agentCoreApiService.installMcpMarketItem(
                workspaceId, marketItemId, request), InstallMcpMarketItemResult.class);
    }

    private boolean declaresExecutionRole(McpMarketItemResult template) {
        if (!StringUtils.hasText(template.getTemplateInputSchema())) return false;
        try {
            JsonNode schema = objectMapper.readTree(template.getTemplateInputSchema());
            return schema.at("/properties/deploymentConfig/properties/runtimeConfiguration/properties")
                    .has("executionRoleArn");
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("知识库连接模板的配置格式无效", exception);
        }
    }
}
