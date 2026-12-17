package com.funagent.dto.params.agentcore.access;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.ArrayList;
import java.util.List;
import lombok.Data;

@Data
@Schema(description = "AgentCore Workspace 内按真实资源标识分组的资源集合")
public class SelectedWorkspaceResources {
    private List<String> managedAgentIds = new ArrayList<>();
    private List<String> customAgentIds = new ArrayList<>();
    private List<String> externalAgentIds = new ArrayList<>();
    private List<String> serviceEndpointIds = new ArrayList<>();
    private List<String> modelConnectionIds = new ArrayList<>();
    private List<String> modelIds = new ArrayList<>();
    private List<String> credentialIds = new ArrayList<>();
    private List<String> mcpServerIds = new ArrayList<>();
    private List<String> knowledgeBaseIds = new ArrayList<>();
    private List<String> skillNames = new ArrayList<>();
    private List<String> memoryStoreNames = new ArrayList<>();
}
