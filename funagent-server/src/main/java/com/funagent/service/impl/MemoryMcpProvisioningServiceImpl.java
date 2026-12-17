package com.funagent.service.impl;

import com.funagent.config.AgentCoreProperties;
import com.funagent.dto.params.agentcore.mcpmarket.InstallMcpMarketItemParam;
import com.funagent.dto.result.agentcore.mcpmarket.InstallMcpMarketItemResult;
import com.funagent.dto.result.agentcore.mcpmarket.McpMarketItemResult;
import com.funagent.entity.WebProperties;
import com.funagent.mapper.agentcore.AgentCoreDtoMapper;
import com.funagent.repository.WebPropertiesRepository;
import com.funagent.service.AgentCoreApiService;
import com.funagent.service.MemoryMcpProvisioningService;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class MemoryMcpProvisioningServiceImpl implements MemoryMcpProvisioningService {

    private static final String MEMORY_OFFICIAL_TAG = "MEMORY";
    private static final String WEB_PROP_ALIYUN_UID = "ALIYUN_UID";
    private static final String WEB_PROP_REGION_ID = "regionId";
    private static final String DEFAULT_REGION_ID = "cn-hangzhou";
    private static final String DEFAULT_ROLE_NAME = "AliyunAgentCoreMcpServerDefaultRole";

    private final AgentCoreApiService agentCoreApiService;
    private final AgentCoreProperties agentCoreProperties;
    private final WebPropertiesRepository webPropertiesRepository;

    @Override
    public InstallMcpMarketItemResult start(
            String workspaceId, String memoryStoreName, String clientToken) {
        String regionId = resolveWebProperty(WEB_PROP_REGION_ID, DEFAULT_REGION_ID);
        McpMarketItemResult template = resolveTemplate(workspaceId, regionId);
        String schema = Optional.ofNullable(template.getTemplateInputSchema()).orElse("");

        InstallMcpMarketItemParam body = new InstallMcpMarketItemParam();
        body.setName(memoryStoreName);
        body.setCustomTags(List.of(memoryStoreName));

        InstallMcpMarketItemParam.DeploymentConfig deployment =
                new InstallMcpMarketItemParam.DeploymentConfig();
        if (schema.contains("networkConfiguration")) {
            InstallMcpMarketItemParam.DeploymentConfigNetworkConfiguration network =
                    new InstallMcpMarketItemParam.DeploymentConfigNetworkConfiguration();
            network.setNetworkMode("PUBLIC");
            deployment.setNetworkConfiguration(network);
        }

        InstallMcpMarketItemParam.DeploymentConfigRuntimeConfiguration runtime =
                new InstallMcpMarketItemParam.DeploymentConfigRuntimeConfiguration();
        Map<String, String> environment = new LinkedHashMap<>();
        environment.put("MEMORY_STORE_NAME", memoryStoreName);
        environment.put("AGENTCORE_WORKSPACE_ID", workspaceId);
        environment.put("AGENTCORE_REGION", regionId);
        runtime.setEnvironmentVariables(environment);
        if (schema.contains("executionRoleArn")) {
            runtime.setExecutionRoleArn(resolveExecutionRoleArn());
        }
        deployment.setRuntimeConfiguration(runtime);
        body.setDeploymentConfig(deployment);

        return AgentCoreDtoMapper.result(
                agentCoreApiService.installMcpMarketItem(
                        workspaceId,
                        template.getMarketItemId(),
                        AgentCoreDtoMapper.toSdk(body, template.getTemplateVersion(), clientToken)),
                InstallMcpMarketItemResult.class);
    }

    @Override
    public McpMarketItemResult getTemplate(String workspaceId) {
        return resolveTemplate(workspaceId, resolveWebProperty(WEB_PROP_REGION_ID, DEFAULT_REGION_ID));
    }

    private McpMarketItemResult resolveTemplate(String workspaceId, String regionId) {
        String configuredId = agentCoreProperties.getMemoryMcpMarketItemId();
        if (!StringUtils.hasText(configuredId)) {
            configuredId = agentCoreProperties.getMemoryMcpMarketItemIds().get(regionId);
        }
        if (!StringUtils.hasText(configuredId)) {
            throw new IllegalStateException(
                    "当前地域 " + regionId + " 尚未配置官方记忆 MCP 模板，请管理员补充地域模板配置");
        }
        return requireUsableTemplate(AgentCoreDtoMapper.result(
                agentCoreApiService.getMcpMarketItem(workspaceId, configuredId.trim()),
                McpMarketItemResult.class));
    }

    private McpMarketItemResult requireUsableTemplate(McpMarketItemResult template) {
        if (template == null
                || !MEMORY_OFFICIAL_TAG.equals(template.getOfficialTag())
                || !StringUtils.hasText(template.getMarketItemId())
                || !StringUtils.hasText(template.getTemplateVersion())) {
            throw new IllegalStateException("管理员配置的记忆 MCP 模板不可用");
        }
        return template;
    }

    private String resolveExecutionRoleArn() {
        if (StringUtils.hasText(agentCoreProperties.getMemoryMcpExecutionRoleArn())) {
            return agentCoreProperties.getMemoryMcpExecutionRoleArn().trim();
        }
        String aliyunUid = resolveWebProperty(WEB_PROP_ALIYUN_UID, null);
        if (!StringUtils.hasText(aliyunUid)) {
            throw new IllegalStateException(
                    "系统尚未配置记忆 MCP 执行角色，请管理员先完善阿里云账号配置");
        }
        return "acs:ram::" + aliyunUid.trim() + ":role/" + DEFAULT_ROLE_NAME;
    }

    private String resolveWebProperty(String key, String fallback) {
        return webPropertiesRepository.findById(key)
                .map(WebProperties::getProV)
                .filter(StringUtils::hasText)
                .map(String::trim)
                .orElse(fallback);
    }
}
