package com.funagent.service;

import com.aliyun.agentcore20260804.models.*;

/**
 * Strongly typed boundary around the generated AgentCore OpenAPI client.
 *
 * <p>Business controllers and services must depend on this interface instead of invoking the
 * generated client directly.
 */
public interface AgentCoreApiService {

    ListWorkspacesResponse listWorkspaces(ListWorkspacesRequest request);

    GetWorkspaceResponse getWorkspace(String workspaceId);

    ListManagedAgentsResponse listManagedAgents(String workspaceId, ListManagedAgentsRequest request);

    CreateManagedAgentResponse createManagedAgent(String workspaceId, CreateManagedAgentRequest request);

    GetManagedAgentResponse getManagedAgent(String workspaceId, String agentId);

    UpdateManagedAgentResponse updateManagedAgent(
            String workspaceId, String agentId, UpdateManagedAgentRequest request);

    DeleteManagedAgentResponse deleteManagedAgent(String workspaceId, String agentId);

    ListCustomAgentsResponse listCustomAgents(String workspaceId, ListCustomAgentsRequest request);

    CreateCustomAgentResponse createCustomAgent(String workspaceId, CreateCustomAgentRequest request);

    GetCustomAgentResponse getCustomAgent(String workspaceId, String agentId);

    UpdateCustomAgentResponse updateCustomAgent(
            String workspaceId, String agentId, UpdateCustomAgentRequest request);

    DeleteCustomAgentResponse deleteCustomAgent(String workspaceId, String agentId);

    ListExternalAgentsResponse listExternalAgents(String workspaceId, ListExternalAgentsRequest request);

    CreateExternalAgentResponse createExternalAgent(String workspaceId, CreateExternalAgentRequest request);

    GetExternalAgentResponse getExternalAgent(String workspaceId, String agentId);

    UpdateExternalAgentResponse updateExternalAgent(
            String workspaceId, String agentId, UpdateExternalAgentRequest request);

    DeleteExternalAgentResponse deleteExternalAgent(String workspaceId, String agentId);

    GetExternalAgentBootstrapOptionsResponse getExternalAgentBootstrapOptions(
            String workspaceId, String agentId);

    CreateExternalAgentBootstrapTokenResponse createExternalAgentBootstrapToken(
            String workspaceId, String agentId, CreateExternalAgentBootstrapTokenRequest request);

    GetAgentCodePackageUploadUrlResponse getAgentCodePackageUploadUrl(
            String workspaceId, GetAgentCodePackageUploadUrlRequest request);

    ValidateAgentCodePackageFromOssResponse validateAgentCodePackageFromOss(
            String workspaceId, ValidateAgentCodePackageFromOssRequest request);

    ListServiceEndpointsResponse listServiceEndpoints(
            String workspaceId, ListServiceEndpointsRequest request);

    GetServiceEndpointResponse getServiceEndpoint(String workspaceId, String serviceEndpointId);

    GetServiceEndpointApiKeyResponse getServiceEndpointApiKey(
            String workspaceId, String serviceEndpointId, GetServiceEndpointApiKeyRequest request);

    ListModelConnectionsResponse listModelConnections(
            String workspaceId, ListModelConnectionsRequest request);

    CreateModelConnectionResponse createModelConnection(
            String workspaceId, CreateModelConnectionRequest request);

    GetModelConnectionResponse getModelConnection(String workspaceId, String connectionId);

    UpdateModelConnectionResponse updateModelConnection(
            String workspaceId, String connectionId, UpdateModelConnectionRequest request);

    DeleteModelConnectionResponse deleteModelConnection(String workspaceId, String connectionId);

    ListModelsResponse listModels(String workspaceId, ListModelsRequest request);

    CreateModelResponse createModel(String workspaceId, CreateModelRequest request);

    GetModelResponse getModel(String workspaceId, String modelId);

    UpdateModelResponse updateModel(String workspaceId, String modelId, UpdateModelRequest request);

    DeleteModelResponse deleteModel(String workspaceId, String modelId);

    ListCredentialsResponse listCredentials(String workspaceId, ListCredentialsRequest request);

    CreateCredentialResponse createCredential(String workspaceId, CreateCredentialRequest request);

    GetCredentialResponse getCredential(String workspaceId, String credentialId);

    UpdateCredentialResponse updateCredential(
            String workspaceId, String credentialId, UpdateCredentialRequest request);

    DeleteCredentialResponse deleteCredential(String workspaceId, String credentialId);

    ListMcpsResponse listMcps(String workspaceId, ListMcpsRequest request);

    CreateMcpResponse createMcp(String workspaceId, CreateMcpRequest request);

    GetMcpResponse getMcp(String workspaceId, String mcpServerId);

    UpdateMcpResponse updateMcp(String workspaceId, String mcpServerId, UpdateMcpRequest request);

    DeleteMcpResponse deleteMcp(String workspaceId, String mcpServerId);

    ListMcpToolsResponse listMcpTools(
            String workspaceId, String mcpServerId, ListMcpToolsRequest request);

    ListMcpMarketItemsResponse listMcpMarketItems(
            String workspaceId, ListMcpMarketItemsRequest request);

    GetMcpMarketItemResponse getMcpMarketItem(String workspaceId, String marketItemId);

    InstallMcpMarketItemResponse installMcpMarketItem(
            String workspaceId, String marketItemId, InstallMcpMarketItemRequest request);

    ListSkillsResponse listSkills(String workspaceId, ListSkillsRequest request);

    GetSkillDetailResponse getSkillDetail(String workspaceId, String skillName);

    GetSkillVersionDetailResponse getSkillVersionDetail(
            String workspaceId, String skillName, String skillVersion);

    CreateSkillDraftResponse createSkillDraft(String workspaceId, CreateSkillDraftRequest request);

    GetSkillImportFileUrlResponse getSkillImportFileUrl(
            String workspaceId, GetSkillImportFileUrlRequest request);

    PrecheckSkillUploadViaOssResponse precheckSkillUploadViaOss(
            String workspaceId, PrecheckSkillUploadViaOssRequest request);

    UploadSkillViaOssResponse uploadSkillViaOss(String workspaceId, UploadSkillViaOssRequest request);

    SubmitSkillVersionResponse submitSkillVersion(
            String workspaceId, String skillName, String skillVersion, SubmitSkillVersionRequest request);

    PublishSkillVersionResponse publishSkillVersion(
            String workspaceId, String skillName, String skillVersion, PublishSkillVersionRequest request);

    RedraftSkillVersionResponse redraftSkillVersion(
            String workspaceId, String skillName, String skillVersion, RedraftSkillVersionRequest request);

    DeleteSkillResponse deleteSkill(String workspaceId, String skillName);

    DeleteSkillDraftResponse deleteSkillDraft(String workspaceId, String skillName);

    ListMemoryStoresResponse listMemoryStores(String workspaceId, ListMemoryStoresRequest request);

    CreateMemoryStoreResponse createMemoryStore(String workspaceId, CreateMemoryStoreRequest request);

    GetMemoryStoreResponse getMemoryStore(String workspaceId, String memoryStoreName);

    UpdateMemoryStoreResponse updateMemoryStore(
            String workspaceId, String memoryStoreName, UpdateMemoryStoreRequest request);

    DeleteMemoryStoreResponse deleteMemoryStore(String workspaceId, String memoryStoreName);

    AddMemoriesResponse addMemories(
            String workspaceId, String memoryStoreName, AddMemoriesRequest request);

    ListMemoriesResponse listMemories(
            String workspaceId, String memoryStoreName, ListMemoriesRequest request);

    SearchMemoriesResponse searchMemories(
            String workspaceId, String memoryStoreName, SearchMemoriesRequest request);

    GetMemoryResponse getMemory(String workspaceId, String memoryStoreName, String memoryId);

    UpdateMemoryResponse updateMemory(
            String workspaceId,
            String memoryStoreName,
            String memoryId,
            UpdateMemoryRequest request);

    DeleteMemoryResponse deleteMemory(String workspaceId, String memoryStoreName, String memoryId);

    GetMemoryTaskResponse getMemoryTask(
            String workspaceId, String memoryStoreName, String taskId);

    ListMemorySessionsResponse listMemorySessions(
            String workspaceId, String memoryStoreName, ListMemorySessionsRequest request);

    ListMemorySessionMessagesResponse listMemorySessionMessages(
            String workspaceId, String memoryStoreName, ListMemorySessionMessagesRequest request);

    DeleteMemorySessionResponse deleteMemorySession(
            String workspaceId, String memoryStoreName, String sessionId, DeleteMemorySessionRequest request);

    CreateMemoryRuleResponse createMemoryRule(
            String workspaceId, String memoryStoreName, CreateMemoryRuleRequest request);

    ListMemoryRulesResponse listMemoryRules(
            String workspaceId, String memoryStoreName, ListMemoryRulesRequest request);

    GetMemoryRuleResponse getMemoryRule(String workspaceId, String memoryStoreName, String ruleId);

    UpdateMemoryRuleResponse updateMemoryRule(
            String workspaceId, String memoryStoreName, String ruleId, UpdateMemoryRuleRequest request);

    DeleteMemoryRuleResponse deleteMemoryRule(String workspaceId, String memoryStoreName, String ruleId);

    ListMemoryTasksResponse listMemoryTasks(
            String workspaceId, String memoryStoreName, ListMemoryTasksRequest request);

    RetryMemoryTaskResponse retryMemoryTask(String workspaceId, String memoryStoreName, String taskId);

    RevokeMemoryResponse revokeMemory(String workspaceId, String memoryStoreName, String memoryId);
}
