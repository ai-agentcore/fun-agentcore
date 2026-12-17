package com.funagent.service.impl;

import com.aliyun.agentcore20260804.Client;
import com.aliyun.agentcore20260804.models.*;
import com.aliyun.tea.TeaException;
import com.funagent.client.AgentCoreClientFactory;
import com.funagent.core.exception.BusinessException;
import com.funagent.core.exception.ErrorCode;
import com.funagent.service.AgentCoreApiService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/** Typed AgentCore OpenAPI adapter. Business orchestration belongs in higher-level services. */
@Slf4j
@Service
@RequiredArgsConstructor
public class AgentCoreApiServiceImpl implements AgentCoreApiService {

    private final AgentCoreClientFactory clientFactory;

    @Override
    public ListWorkspacesResponse listWorkspaces(ListWorkspacesRequest request) {
        return execute("ListWorkspaces", client -> client.listWorkspaces(request));
    }

    @Override
    public GetWorkspaceResponse getWorkspace(String workspaceId) {
        return execute(
                "GetWorkspace",
                client -> client.getWorkspace(workspaceId, new GetWorkspaceRequest()));
    }

    @Override
    public ListManagedAgentsResponse listManagedAgents(
            String workspaceId, ListManagedAgentsRequest request) {
        return execute("ListManagedAgents", client -> client.listManagedAgents(workspaceId, request));
    }

    @Override
    public CreateManagedAgentResponse createManagedAgent(
            String workspaceId, CreateManagedAgentRequest request) {
        return execute("CreateManagedAgent", client -> client.createManagedAgent(workspaceId, request));
    }

    @Override
    public GetManagedAgentResponse getManagedAgent(String workspaceId, String agentId) {
        return execute(
                "GetManagedAgent",
                client -> client.getManagedAgent(workspaceId, agentId, new GetManagedAgentRequest()));
    }

    @Override
    public UpdateManagedAgentResponse updateManagedAgent(
            String workspaceId, String agentId, UpdateManagedAgentRequest request) {
        return execute(
                "UpdateManagedAgent",
                client -> client.updateManagedAgent(workspaceId, agentId, request));
    }

    @Override
    public DeleteManagedAgentResponse deleteManagedAgent(String workspaceId, String agentId) {
        return execute(
                "DeleteManagedAgent",
                client -> client.deleteManagedAgent(workspaceId, agentId, new DeleteManagedAgentRequest()));
    }

    @Override
    public ListCustomAgentsResponse listCustomAgents(
            String workspaceId, ListCustomAgentsRequest request) {
        return execute("ListCustomAgents", client -> client.listCustomAgents(workspaceId, request));
    }

    @Override
    public CreateCustomAgentResponse createCustomAgent(
            String workspaceId, CreateCustomAgentRequest request) {
        return execute("CreateCustomAgent", client -> client.createCustomAgent(workspaceId, request));
    }

    @Override
    public GetCustomAgentResponse getCustomAgent(String workspaceId, String agentId) {
        return execute(
                "GetCustomAgent",
                client -> client.getCustomAgent(workspaceId, agentId, new GetCustomAgentRequest()));
    }

    @Override
    public UpdateCustomAgentResponse updateCustomAgent(
            String workspaceId, String agentId, UpdateCustomAgentRequest request) {
        return execute(
                "UpdateCustomAgent",
                client -> client.updateCustomAgent(workspaceId, agentId, request));
    }

    @Override
    public DeleteCustomAgentResponse deleteCustomAgent(String workspaceId, String agentId) {
        return execute(
                "DeleteCustomAgent",
                client -> client.deleteCustomAgent(workspaceId, agentId, new DeleteCustomAgentRequest()));
    }

    @Override
    public ListExternalAgentsResponse listExternalAgents(
            String workspaceId, ListExternalAgentsRequest request) {
        return execute("ListExternalAgents", client -> client.listExternalAgents(workspaceId, request));
    }

    @Override
    public CreateExternalAgentResponse createExternalAgent(
            String workspaceId, CreateExternalAgentRequest request) {
        return execute("CreateExternalAgent", client -> client.createExternalAgent(workspaceId, request));
    }

    @Override
    public GetExternalAgentResponse getExternalAgent(String workspaceId, String agentId) {
        return execute(
                "GetExternalAgent",
                client -> client.getExternalAgent(workspaceId, agentId, new GetExternalAgentRequest()));
    }

    @Override
    public UpdateExternalAgentResponse updateExternalAgent(
            String workspaceId, String agentId, UpdateExternalAgentRequest request) {
        return execute(
                "UpdateExternalAgent",
                client -> client.updateExternalAgent(workspaceId, agentId, request));
    }

    @Override
    public DeleteExternalAgentResponse deleteExternalAgent(String workspaceId, String agentId) {
        return execute(
                "DeleteExternalAgent",
                client -> client.deleteExternalAgent(workspaceId, agentId, new DeleteExternalAgentRequest()));
    }

    @Override
    public GetExternalAgentBootstrapOptionsResponse getExternalAgentBootstrapOptions(
            String workspaceId, String agentId) {
        return execute(
                "GetExternalAgentBootstrapOptions",
                client -> client.getExternalAgentBootstrapOptions(
                        workspaceId, agentId, new GetExternalAgentBootstrapOptionsRequest()));
    }

    @Override
    public CreateExternalAgentBootstrapTokenResponse createExternalAgentBootstrapToken(
            String workspaceId,
            String agentId,
            CreateExternalAgentBootstrapTokenRequest request) {
        return execute(
                "CreateExternalAgentBootstrapToken",
                client -> client.createExternalAgentBootstrapToken(workspaceId, agentId, request));
    }

    @Override
    public GetAgentCodePackageUploadUrlResponse getAgentCodePackageUploadUrl(
            String workspaceId, GetAgentCodePackageUploadUrlRequest request) {
        return execute(
                "GetAgentCodePackageUploadUrl",
                client -> client.getAgentCodePackageUploadUrl(workspaceId, request));
    }

    @Override
    public ValidateAgentCodePackageFromOssResponse validateAgentCodePackageFromOss(
            String workspaceId, ValidateAgentCodePackageFromOssRequest request) {
        return execute(
                "ValidateAgentCodePackageFromOss",
                client -> client.validateAgentCodePackageFromOss(workspaceId, request));
    }

    @Override
    public ListServiceEndpointsResponse listServiceEndpoints(
            String workspaceId, ListServiceEndpointsRequest request) {
        return execute(
                "ListServiceEndpoints", client -> client.listServiceEndpoints(workspaceId, request));
    }

    @Override
    public GetServiceEndpointResponse getServiceEndpoint(
            String workspaceId, String serviceEndpointId) {
        return execute(
                "GetServiceEndpoint",
                client -> client.getServiceEndpoint(
                        workspaceId, serviceEndpointId, new GetServiceEndpointRequest()));
    }

    @Override
    public GetServiceEndpointApiKeyResponse getServiceEndpointApiKey(
            String workspaceId,
            String serviceEndpointId,
            GetServiceEndpointApiKeyRequest request) {
        return execute(
                "GetServiceEndpointApiKey",
                client -> client.getServiceEndpointApiKey(workspaceId, serviceEndpointId, request));
    }

    @Override
    public ListModelConnectionsResponse listModelConnections(
            String workspaceId, ListModelConnectionsRequest request) {
        return execute(
                "ListModelConnections", client -> client.listModelConnections(workspaceId, request));
    }

    @Override
    public CreateModelConnectionResponse createModelConnection(
            String workspaceId, CreateModelConnectionRequest request) {
        return execute(
                "CreateModelConnection", client -> client.createModelConnection(workspaceId, request));
    }

    @Override
    public GetModelConnectionResponse getModelConnection(String workspaceId, String connectionId) {
        return execute(
                "GetModelConnection",
                client -> client.getModelConnection(
                        workspaceId, connectionId, new GetModelConnectionRequest()));
    }

    @Override
    public UpdateModelConnectionResponse updateModelConnection(
            String workspaceId, String connectionId, UpdateModelConnectionRequest request) {
        return execute(
                "UpdateModelConnection",
                client -> client.updateModelConnection(workspaceId, connectionId, request));
    }

    @Override
    public DeleteModelConnectionResponse deleteModelConnection(
            String workspaceId, String connectionId) {
        return execute(
                "DeleteModelConnection",
                client -> client.deleteModelConnection(
                        workspaceId, connectionId, new DeleteModelConnectionRequest()));
    }

    @Override
    public ListModelsResponse listModels(String workspaceId, ListModelsRequest request) {
        return execute("ListModels", client -> client.listModels(workspaceId, request));
    }

    @Override
    public CreateModelResponse createModel(String workspaceId, CreateModelRequest request) {
        return execute("CreateModel", client -> client.createModel(workspaceId, request));
    }

    @Override
    public GetModelResponse getModel(String workspaceId, String modelId) {
        return execute(
                "GetModel", client -> client.getModel(workspaceId, modelId, new GetModelRequest()));
    }

    @Override
    public UpdateModelResponse updateModel(
            String workspaceId, String modelId, UpdateModelRequest request) {
        return execute("UpdateModel", client -> client.updateModel(workspaceId, modelId, request));
    }

    @Override
    public DeleteModelResponse deleteModel(String workspaceId, String modelId) {
        return execute(
                "DeleteModel",
                client -> client.deleteModel(workspaceId, modelId, new DeleteModelRequest()));
    }

    @Override
    public ListCredentialsResponse listCredentials(
            String workspaceId, ListCredentialsRequest request) {
        return execute("ListCredentials", client -> client.listCredentials(workspaceId, request));
    }

    @Override
    public CreateCredentialResponse createCredential(
            String workspaceId, CreateCredentialRequest request) {
        return execute("CreateCredential", client -> client.createCredential(workspaceId, request));
    }

    @Override
    public GetCredentialResponse getCredential(String workspaceId, String credentialId) {
        return execute(
                "GetCredential",
                client -> client.getCredential(workspaceId, credentialId, new GetCredentialRequest()));
    }

    @Override
    public UpdateCredentialResponse updateCredential(
            String workspaceId, String credentialId, UpdateCredentialRequest request) {
        return execute(
                "UpdateCredential",
                client -> client.updateCredential(workspaceId, credentialId, request));
    }

    @Override
    public DeleteCredentialResponse deleteCredential(String workspaceId, String credentialId) {
        return execute(
                "DeleteCredential",
                client -> client.deleteCredential(
                        workspaceId, credentialId, new DeleteCredentialRequest()));
    }

    @Override
    public ListMcpsResponse listMcps(String workspaceId, ListMcpsRequest request) {
        return execute("ListMcps", client -> client.listMcps(workspaceId, request));
    }

    @Override
    public CreateMcpResponse createMcp(String workspaceId, CreateMcpRequest request) {
        return execute("CreateMcp", client -> client.createMcp(workspaceId, request));
    }

    @Override
    public GetMcpResponse getMcp(String workspaceId, String mcpServerId) {
        return execute(
                "GetMcp", client -> client.getMcp(workspaceId, mcpServerId, new GetMcpRequest()));
    }

    @Override
    public UpdateMcpResponse updateMcp(
            String workspaceId, String mcpServerId, UpdateMcpRequest request) {
        return execute("UpdateMcp", client -> client.updateMcp(workspaceId, mcpServerId, request));
    }

    @Override
    public DeleteMcpResponse deleteMcp(String workspaceId, String mcpServerId) {
        return execute(
                "DeleteMcp",
                // DeleteMcp puts mcpServerId before workspaceId in the generated SDK.
                client -> client.deleteMcp(mcpServerId, workspaceId, new DeleteMcpRequest()));
    }

    @Override
    public ListMcpToolsResponse listMcpTools(
            String workspaceId, String mcpServerId, ListMcpToolsRequest request) {
        return execute(
                "ListMcpTools", client -> client.listMcpTools(workspaceId, mcpServerId, request));
    }

    @Override
    public ListMcpMarketItemsResponse listMcpMarketItems(
            String workspaceId, ListMcpMarketItemsRequest request) {
        return execute(
                "ListMcpMarketItems", client -> client.listMcpMarketItems(workspaceId, request));
    }

    @Override
    public GetMcpMarketItemResponse getMcpMarketItem(String workspaceId, String marketItemId) {
        return execute(
                "GetMcpMarketItem",
                client -> client.getMcpMarketItem(
                        workspaceId, marketItemId, new GetMcpMarketItemRequest()));
    }

    @Override
    public InstallMcpMarketItemResponse installMcpMarketItem(
            String workspaceId, String marketItemId, InstallMcpMarketItemRequest request) {
        return execute(
                "InstallMcpMarketItem",
                client -> client.installMcpMarketItem(workspaceId, marketItemId, request));
    }

    @Override
    public ListSkillsResponse listSkills(String workspaceId, ListSkillsRequest request) {
        return execute("ListSkills", client -> client.listSkills(workspaceId, request));
    }

    @Override
    public GetSkillDetailResponse getSkillDetail(String workspaceId, String skillName) {
        return execute(
                "GetSkillDetail",
                client -> client.getSkillDetail(workspaceId, skillName, new GetSkillDetailRequest()));
    }

    @Override
    public GetSkillVersionDetailResponse getSkillVersionDetail(
            String workspaceId, String skillName, String skillVersion) {
        return execute(
                "GetSkillVersionDetail",
                client -> client.getSkillVersionDetail(
                        workspaceId,
                        skillName,
                        skillVersion,
                        new GetSkillVersionDetailRequest()));
    }

    @Override
    public CreateSkillDraftResponse createSkillDraft(String workspaceId, CreateSkillDraftRequest request) {
        return execute("CreateSkillDraft", client -> client.createSkillDraft(workspaceId, request));
    }

    @Override
    public GetSkillImportFileUrlResponse getSkillImportFileUrl(
            String workspaceId, GetSkillImportFileUrlRequest request) {
        return execute("GetSkillImportFileUrl", client -> client.getSkillImportFileUrl(workspaceId, request));
    }

    @Override
    public PrecheckSkillUploadViaOssResponse precheckSkillUploadViaOss(
            String workspaceId, PrecheckSkillUploadViaOssRequest request) {
        return execute("PrecheckSkillUploadViaOss", client -> client.precheckSkillUploadViaOss(workspaceId, request));
    }

    @Override
    public UploadSkillViaOssResponse uploadSkillViaOss(String workspaceId, UploadSkillViaOssRequest request) {
        return execute("UploadSkillViaOss", client -> client.uploadSkillViaOss(workspaceId, request));
    }

    @Override
    public SubmitSkillVersionResponse submitSkillVersion(
            String workspaceId, String skillName, String skillVersion, SubmitSkillVersionRequest request) {
        return execute("SubmitSkillVersion", client -> client.submitSkillVersion(workspaceId, skillName, skillVersion, request));
    }

    @Override
    public PublishSkillVersionResponse publishSkillVersion(
            String workspaceId, String skillName, String skillVersion, PublishSkillVersionRequest request) {
        return execute("PublishSkillVersion", client -> client.publishSkillVersion(workspaceId, skillName, skillVersion, request));
    }

    @Override
    public RedraftSkillVersionResponse redraftSkillVersion(
            String workspaceId, String skillName, String skillVersion, RedraftSkillVersionRequest request) {
        return execute("RedraftSkillVersion", client -> client.redraftSkillVersion(workspaceId, skillName, skillVersion, request));
    }

    @Override
    public DeleteSkillResponse deleteSkill(String workspaceId, String skillName) {
        return execute("DeleteSkill", client -> client.deleteSkill(workspaceId, skillName, new DeleteSkillRequest()));
    }

    @Override
    public DeleteSkillDraftResponse deleteSkillDraft(String workspaceId, String skillName) {
        return execute("DeleteSkillDraft", client -> client.deleteSkillDraft(workspaceId, skillName, new DeleteSkillDraftRequest()));
    }

    @Override
    public ListMemoryStoresResponse listMemoryStores(
            String workspaceId, ListMemoryStoresRequest request) {
        return execute("ListMemoryStores", client -> client.listMemoryStores(workspaceId, request));
    }

    @Override
    public CreateMemoryStoreResponse createMemoryStore(
            String workspaceId, CreateMemoryStoreRequest request) {
        return execute("CreateMemoryStore", client -> client.createMemoryStore(workspaceId, request));
    }

    @Override
    public GetMemoryStoreResponse getMemoryStore(String workspaceId, String memoryStoreName) {
        return execute(
                "GetMemoryStore",
                client -> client.getMemoryStore(
                        workspaceId, memoryStoreName, new GetMemoryStoreRequest()));
    }

    @Override
    public UpdateMemoryStoreResponse updateMemoryStore(
            String workspaceId, String memoryStoreName, UpdateMemoryStoreRequest request) {
        return execute(
                "UpdateMemoryStore",
                client -> client.updateMemoryStore(workspaceId, memoryStoreName, request));
    }

    @Override
    public DeleteMemoryStoreResponse deleteMemoryStore(
            String workspaceId, String memoryStoreName) {
        return execute(
                "DeleteMemoryStore",
                client -> client.deleteMemoryStore(
                        workspaceId, memoryStoreName, new DeleteMemoryStoreRequest()));
    }

    @Override
    public AddMemoriesResponse addMemories(
            String workspaceId, String memoryStoreName, AddMemoriesRequest request) {
        return execute(
                "AddMemories", client -> client.addMemories(workspaceId, memoryStoreName, request));
    }

    @Override
    public ListMemoriesResponse listMemories(
            String workspaceId, String memoryStoreName, ListMemoriesRequest request) {
        return execute(
                "ListMemories", client -> client.listMemories(workspaceId, memoryStoreName, request));
    }

    @Override
    public SearchMemoriesResponse searchMemories(
            String workspaceId, String memoryStoreName, SearchMemoriesRequest request) {
        return execute(
                "SearchMemories", client -> client.searchMemories(workspaceId, memoryStoreName, request));
    }

    @Override
    public GetMemoryResponse getMemory(
            String workspaceId, String memoryStoreName, String memoryId) {
        return execute(
                "GetMemory",
                client -> client.getMemory(
                        workspaceId, memoryStoreName, memoryId, new GetMemoryRequest()));
    }

    @Override
    public UpdateMemoryResponse updateMemory(
            String workspaceId,
            String memoryStoreName,
            String memoryId,
            UpdateMemoryRequest request) {
        return execute(
                "UpdateMemory",
                client -> client.updateMemory(workspaceId, memoryStoreName, memoryId, request));
    }

    @Override
    public DeleteMemoryResponse deleteMemory(
            String workspaceId, String memoryStoreName, String memoryId) {
        return execute(
                "DeleteMemory",
                client -> client.deleteMemory(
                        workspaceId, memoryStoreName, memoryId, new DeleteMemoryRequest()));
    }

    @Override
    public GetMemoryTaskResponse getMemoryTask(
            String workspaceId, String memoryStoreName, String taskId) {
        return execute(
                "GetMemoryTask",
                client -> client.getMemoryTask(
                        workspaceId, memoryStoreName, taskId, new GetMemoryTaskRequest()));
    }

    @Override
    public ListMemorySessionsResponse listMemorySessions(
            String workspaceId, String memoryStoreName, ListMemorySessionsRequest request) {
        return execute("ListMemorySessions",
                client -> client.listMemorySessions(workspaceId, memoryStoreName, request));
    }

    @Override
    public ListMemorySessionMessagesResponse listMemorySessionMessages(
            String workspaceId, String memoryStoreName, ListMemorySessionMessagesRequest request) {
        return execute("ListMemorySessionMessages",
                client -> client.listMemorySessionMessages(workspaceId, memoryStoreName, request));
    }

    @Override
    public DeleteMemorySessionResponse deleteMemorySession(
            String workspaceId, String memoryStoreName, String sessionId, DeleteMemorySessionRequest request) {
        return execute("DeleteMemorySession",
                client -> client.deleteMemorySession(workspaceId, memoryStoreName, sessionId, request));
    }

    @Override
    public CreateMemoryRuleResponse createMemoryRule(
            String workspaceId, String memoryStoreName, CreateMemoryRuleRequest request) {
        return execute("CreateMemoryRule",
                client -> client.createMemoryRule(workspaceId, memoryStoreName, request));
    }

    @Override
    public ListMemoryRulesResponse listMemoryRules(
            String workspaceId, String memoryStoreName, ListMemoryRulesRequest request) {
        return execute("ListMemoryRules",
                client -> client.listMemoryRules(workspaceId, memoryStoreName, request));
    }

    @Override
    public GetMemoryRuleResponse getMemoryRule(String workspaceId, String memoryStoreName, String ruleId) {
        return execute("GetMemoryRule",
                client -> client.getMemoryRule(workspaceId, memoryStoreName, ruleId, new GetMemoryRuleRequest()));
    }

    @Override
    public UpdateMemoryRuleResponse updateMemoryRule(
            String workspaceId, String memoryStoreName, String ruleId, UpdateMemoryRuleRequest request) {
        return execute("UpdateMemoryRule",
                client -> client.updateMemoryRule(workspaceId, memoryStoreName, ruleId, request));
    }

    @Override
    public DeleteMemoryRuleResponse deleteMemoryRule(String workspaceId, String memoryStoreName, String ruleId) {
        return execute("DeleteMemoryRule",
                client -> client.deleteMemoryRule(workspaceId, memoryStoreName, ruleId, new DeleteMemoryRuleRequest()));
    }

    @Override
    public ListMemoryTasksResponse listMemoryTasks(
            String workspaceId, String memoryStoreName, ListMemoryTasksRequest request) {
        return execute("ListMemoryTasks",
                client -> client.listMemoryTasks(workspaceId, memoryStoreName, request));
    }

    @Override
    public RetryMemoryTaskResponse retryMemoryTask(String workspaceId, String memoryStoreName, String taskId) {
        return execute("RetryMemoryTask",
                client -> client.retryMemoryTask(workspaceId, memoryStoreName, taskId, new RetryMemoryTaskRequest()));
    }

    @Override
    public RevokeMemoryResponse revokeMemory(String workspaceId, String memoryStoreName, String memoryId) {
        return execute("RevokeMemory",
                client -> client.revokeMemory(workspaceId, memoryStoreName, memoryId, new RevokeMemoryRequest()));
    }

    private <T> T execute(String operation, SdkCall<T> call) {
        try {
            return call.call(clientFactory.requireClient());
        } catch (BusinessException e) {
            throw e;
        } catch (TeaException e) {
            log.warn("AgentCore SDK operation failed operation={}, code={}", operation, e.getCode(), e);
            throw translateTeaException(operation, e);
        } catch (Exception e) {
            log.warn("AgentCore SDK operation failed operation={}", operation, e);
            throw new BusinessException(
                    ErrorCode.INTERNAL_ERROR,
                    e,
                    "AgentCore " + operation + " failed: " + safeMessage(e.getMessage()));
        }
    }

    private static BusinessException translateTeaException(String operation, TeaException e) {
        String detail = "AgentCore " + operation + " failed: " + safeMessage(e.getMessage());
        Integer statusCode = e.getStatusCode();
        if (statusCode == null) {
            return new BusinessException(ErrorCode.INTERNAL_ERROR, e, detail);
        }
        switch (statusCode) {
            case 400:
                return new BusinessException(ErrorCode.INVALID_REQUEST, e, detail);
            case 401:
                return new BusinessException(ErrorCode.UNAUTHORIZED, e, detail);
            case 403:
                return new BusinessException(ErrorCode.FORBIDDEN, e, detail);
            case 404:
                return new BusinessException(ErrorCode.NOT_FOUND, e, operation, safeMessage(e.getMessage()));
            case 409:
                return new BusinessException(ErrorCode.CONFLICT, e, detail);
            default:
                return new BusinessException(ErrorCode.INTERNAL_ERROR, e, detail);
        }
    }

    private static String safeMessage(String message) {
        return message == null || message.trim().isEmpty() ? "upstream request failed" : message;
    }

    @FunctionalInterface
    private interface SdkCall<T> {
        T call(Client client) throws Exception;
    }
}
