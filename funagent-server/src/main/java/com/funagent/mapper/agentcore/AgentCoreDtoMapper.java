package com.funagent.mapper.agentcore;

import com.aliyun.agentcore20260804.models.*;
import com.aliyun.tea.TeaModel;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.funagent.core.exception.BusinessException;
import com.funagent.core.exception.ErrorCode;
import com.funagent.dto.params.agentcore.agent.*;
import com.funagent.dto.params.agentcore.ListKnowledgeBaseConnectionsParam;
import com.funagent.dto.params.agentcore.codepackage.*;
import com.funagent.dto.params.agentcore.credential.*;
import com.funagent.dto.params.agentcore.endpoint.*;
import com.funagent.dto.params.agentcore.mcp.*;
import com.funagent.dto.params.agentcore.mcpmarket.*;
import com.funagent.dto.params.agentcore.memory.*;
import com.funagent.dto.params.agentcore.model.*;
import com.funagent.dto.params.agentcore.skill.*;
import com.funagent.dto.params.agentcore.workspace.*;
import com.funagent.dto.result.agentcore.AgentCorePageResult;
import com.funagent.dto.result.agentcore.KnowledgeBaseConnectionResult;
import com.funagent.dto.result.agentcore.mcp.McpListItemResult;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Converts between FunAgent-owned API DTOs and generated AgentCore SDK models. */
public final class AgentCoreDtoMapper {

    private static final ObjectMapper MAPPER = new ObjectMapper()
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
    private static final TypeReference<Map<String, Object>> MAP_TYPE =
            new TypeReference<Map<String, Object>>() {};

    private AgentCoreDtoMapper() {}

    public static ListWorkspacesRequest toSdk(ListWorkspacesParam source) {
        return build(source, ListWorkspacesRequest.class);
    }

    public static ListManagedAgentsRequest toSdk(ListManagedAgentsParam source) {
        return build(source, ListManagedAgentsRequest.class);
    }

    public static CreateManagedAgentRequest toSdk(
            CreateManagedAgentParam source, String clientToken) {
        return new CreateManagedAgentRequest()
                .setClientToken(clientToken)
                .setBody(build(source, CreateManagedAgentRequest.CreateManagedAgentRequestBody.class));
    }

    public static UpdateManagedAgentRequest toSdk(
            UpdateManagedAgentParam source, String clientToken) {
        return new UpdateManagedAgentRequest()
                .setClientToken(clientToken)
                .setBody(build(source, UpdateManagedAgentRequest.UpdateManagedAgentRequestBody.class));
    }

    public static ListCustomAgentsRequest toSdk(ListCustomAgentsParam source) {
        return build(source, ListCustomAgentsRequest.class);
    }

    public static CreateCustomAgentRequest toSdk(
            CreateCustomAgentParam source, String clientToken) {
        return new CreateCustomAgentRequest()
                .setClientToken(clientToken)
                .setBody(build(source, CreateCustomAgentRequest.CreateCustomAgentRequestBody.class));
    }

    public static UpdateCustomAgentRequest toSdk(
            UpdateCustomAgentParam source, String clientToken) {
        return new UpdateCustomAgentRequest()
                .setClientToken(clientToken)
                .setBody(build(source, UpdateCustomAgentRequest.UpdateCustomAgentRequestBody.class));
    }

    public static ListExternalAgentsRequest toSdk(ListExternalAgentsParam source) {
        return build(source, ListExternalAgentsRequest.class);
    }

    public static CreateExternalAgentRequest toSdk(
            CreateExternalAgentParam source, String clientToken) {
        return new CreateExternalAgentRequest()
                .setClientToken(clientToken)
                .setBody(build(source, CreateExternalAgentRequest.CreateExternalAgentRequestBody.class));
    }

    public static UpdateExternalAgentRequest toSdk(
            UpdateExternalAgentParam source, String clientToken) {
        return new UpdateExternalAgentRequest()
                .setClientToken(clientToken)
                .setBody(build(source, UpdateExternalAgentRequest.UpdateExternalAgentRequestBody.class));
    }

    public static CreateExternalAgentBootstrapTokenRequest toSdk(
            CreateExternalAgentBootstrapTokenParam source) {
        return build(source, CreateExternalAgentBootstrapTokenRequest.class);
    }

    public static GetAgentCodePackageUploadUrlRequest toSdk(
            GetAgentCodePackageUploadUrlParam source) {
        return new GetAgentCodePackageUploadUrlRequest()
                .setBody(build(
                        source,
                        GetAgentCodePackageUploadUrlRequest
                                .GetAgentCodePackageUploadUrlRequestBody.class));
    }

    public static ValidateAgentCodePackageFromOssRequest toSdk(
            ValidateAgentCodePackageFromOssParam source) {
        return new ValidateAgentCodePackageFromOssRequest()
                .setBody(build(
                        source,
                        ValidateAgentCodePackageFromOssRequest
                                .ValidateAgentCodePackageFromOssRequestBody.class));
    }

    public static ListServiceEndpointsRequest toSdk(ListServiceEndpointsParam source) {
        return build(source, ListServiceEndpointsRequest.class);
    }

    public static GetServiceEndpointApiKeyRequest toSdk(GetServiceEndpointApiKeyParam source) {
        return build(source, GetServiceEndpointApiKeyRequest.class);
    }

    public static ListModelConnectionsRequest toSdk(ListModelConnectionsParam source) {
        return build(source, ListModelConnectionsRequest.class);
    }

    public static CreateModelConnectionRequest toSdk(
            CreateModelConnectionParam source, String clientToken) {
        return new CreateModelConnectionRequest()
                .setClientToken(clientToken)
                .setBody(build(
                        source,
                        CreateModelConnectionRequest.CreateModelConnectionRequestBody.class));
    }

    public static UpdateModelConnectionRequest toSdk(
            UpdateModelConnectionParam source, String clientToken) {
        return new UpdateModelConnectionRequest()
                .setClientToken(clientToken)
                .setBody(build(
                        source,
                        UpdateModelConnectionRequest.UpdateModelConnectionRequestBody.class));
    }

    public static ListModelsRequest toSdk(ListModelsParam source) {
        return build(source, ListModelsRequest.class);
    }

    public static CreateModelRequest toSdk(CreateModelParam source, String clientToken) {
        return new CreateModelRequest()
                .setClientToken(clientToken)
                .setBody(build(source, CreateModelRequest.CreateModelRequestBody.class));
    }

    public static UpdateModelRequest toSdk(UpdateModelParam source, String clientToken) {
        return new UpdateModelRequest()
                .setClientToken(clientToken)
                .setBody(build(source, UpdateModelRequest.UpdateModelRequestBody.class));
    }

    public static ListCredentialsRequest toSdk(ListCredentialsParam source) {
        return build(source, ListCredentialsRequest.class);
    }

    public static CreateCredentialRequest toSdk(
            CreateCredentialParam source, String clientToken) {
        return new CreateCredentialRequest()
                .setClientToken(clientToken)
                .setBody(build(source, CreateCredentialRequest.CreateCredentialRequestBody.class));
    }

    public static UpdateCredentialRequest toSdk(
            UpdateCredentialParam source, String clientToken) {
        return new UpdateCredentialRequest()
                .setClientToken(clientToken)
                .setBody(build(source, UpdateCredentialRequest.UpdateCredentialRequestBody.class));
    }

    public static ListMcpsRequest toSdk(ListMcpsParam source) {
        return build(source, ListMcpsRequest.class);
    }

    public static ListMcpsRequest toSdk(ListKnowledgeBaseConnectionsParam source) {
        return new ListMcpsRequest()
                .setMaxResults(source.getMaxResults())
                .setNextToken(source.getNextToken())
                .setName(source.getName())
                .setSearchType(source.getSearchType())
                .setCustomTag(source.getCustomTag())
                .setOfficialTag("KNOWLEDGE_BASE")
                .setUsageActive(true);
    }

    public static CreateMcpRequest toSdk(CreateMcpParam source, String clientToken) {
        return new CreateMcpRequest()
                .setClientToken(clientToken)
                .setBody(build(source, CreateMcpRequest.CreateMcpRequestBody.class));
    }

    public static UpdateMcpRequest toSdk(UpdateMcpParam source, String clientToken) {
        return new UpdateMcpRequest()
                .setClientToken(clientToken)
                .setBody(build(source, UpdateMcpRequest.UpdateMcpRequestBody.class));
    }

    public static ListMcpToolsRequest toSdk(ListMcpToolsParam source) {
        return build(source, ListMcpToolsRequest.class);
    }

    public static ListMcpMarketItemsRequest toSdk(ListMcpMarketItemsParam source) {
        return build(source, ListMcpMarketItemsRequest.class);
    }

    public static InstallMcpMarketItemRequest toSdk(
            InstallMcpMarketItemParam source, String templateVersion, String clientToken) {
        return new InstallMcpMarketItemRequest()
                .setTemplateVersion(templateVersion)
                .setClientToken(clientToken)
                .setBody(build(
                        source,
                        InstallMcpMarketItemRequest.InstallMcpMarketItemRequestBody.class));
    }

    public static ListSkillsRequest toSdk(ListSkillsParam source) {
        return build(source, ListSkillsRequest.class);
    }

    public static CreateSkillDraftRequest toSdk(CreateSkillDraftParam source) {
        return new CreateSkillDraftRequest().setBody(build(source, CreateSkillDraftRequest.CreateSkillDraftRequestBody.class));
    }

    public static GetSkillImportFileUrlRequest toSdk(GetSkillImportFileUrlParam source) {
        return build(source, GetSkillImportFileUrlRequest.class);
    }

    public static PrecheckSkillUploadViaOssRequest toSdk(PrecheckSkillUploadViaOssParam source) {
        return new PrecheckSkillUploadViaOssRequest().setBody(build(source, PrecheckSkillUploadViaOssRequest.PrecheckSkillUploadViaOssRequestBody.class));
    }

    public static UploadSkillViaOssRequest toSdk(UploadSkillViaOssParam source) {
        return new UploadSkillViaOssRequest().setBody(build(source, UploadSkillViaOssRequest.UploadSkillViaOssRequestBody.class));
    }

    public static SubmitSkillVersionRequest toSdk(SubmitSkillVersionParam source) {
        return new SubmitSkillVersionRequest().setBody(build(source, SubmitSkillVersionRequest.SubmitSkillVersionRequestBody.class));
    }

    public static PublishSkillVersionRequest toSdk(PublishSkillVersionParam source) {
        return new PublishSkillVersionRequest().setBody(build(source, PublishSkillVersionRequest.PublishSkillVersionRequestBody.class));
    }

    public static RedraftSkillVersionRequest toSdk(RedraftSkillVersionParam source) {
        return new RedraftSkillVersionRequest().setBody(build(source, RedraftSkillVersionRequest.RedraftSkillVersionRequestBody.class));
    }

    public static ListMemoryStoresRequest toSdk(ListMemoryStoresParam source) {
        return build(source, ListMemoryStoresRequest.class);
    }

    public static CreateMemoryStoreRequest toSdk(
            CreateMemoryStoreParam source, String clientToken) {
        return new CreateMemoryStoreRequest()
                .setClientToken(clientToken)
                .setBody(build(
                        source,
                        CreateMemoryStoreRequest.CreateMemoryStoreRequestBody.class));
    }

    public static UpdateMemoryStoreRequest toSdk(
            UpdateMemoryStoreParam source, String clientToken) {
        return new UpdateMemoryStoreRequest()
                .setClientToken(clientToken)
                .setBody(build(
                        source,
                        UpdateMemoryStoreRequest.UpdateMemoryStoreRequestBody.class));
    }

    public static AddMemoriesRequest toSdk(AddMemoriesParam source) {
        return new AddMemoriesRequest()
                .setBody(build(source, AddMemoriesRequest.AddMemoriesRequestBody.class));
    }

    public static ListMemoriesRequest toSdk(ListMemoriesParam source) {
        return build(source, ListMemoriesRequest.class);
    }

    public static SearchMemoriesRequest toSdk(SearchMemoriesParam source) {
        return new SearchMemoriesRequest()
                .setBody(build(source, SearchMemoriesRequest.SearchMemoriesRequestBody.class));
    }

    public static UpdateMemoryRequest toSdk(UpdateMemoryParam source) {
        return new UpdateMemoryRequest()
                .setBody(build(source, UpdateMemoryRequest.UpdateMemoryRequestBody.class));
    }

    public static ListMemorySessionsRequest toSdk(ListMemorySessionsParam source) {
        return build(source, ListMemorySessionsRequest.class);
    }

    public static ListMemorySessionMessagesRequest toSdk(ListMemorySessionMessagesParam source) {
        return build(source, ListMemorySessionMessagesRequest.class);
    }

    public static DeleteMemorySessionRequest toSdk(DeleteMemorySessionParam source) {
        return build(source, DeleteMemorySessionRequest.class);
    }

    public static CreateMemoryRuleRequest toSdk(CreateMemoryRuleParam source) {
        return new CreateMemoryRuleRequest()
                .setBody(build(source, CreateMemoryRuleRequest.CreateMemoryRuleRequestBody.class));
    }

    public static ListMemoryRulesRequest toSdk(ListMemoryRulesParam source) {
        return build(source, ListMemoryRulesRequest.class);
    }

    public static UpdateMemoryRuleRequest toSdk(UpdateMemoryRuleParam source) {
        return new UpdateMemoryRuleRequest()
                .setBody(build(source, UpdateMemoryRuleRequest.UpdateMemoryRuleRequestBody.class));
    }

    public static ListMemoryTasksRequest toSdk(ListMemoryTasksParam source) {
        return build(source, ListMemoryTasksRequest.class);
    }

    /** Maps an AgentCore response body's data object to a FunAgent result DTO. */
    public static <T> T result(Object response, Class<T> resultType) {
        Object body = invoke(response, "getBody");
        Object data = invoke(body, "getData");
        return convertTeaModel(data, resultType);
    }

    /** Maps an unpaginated AgentCore data array without exposing SDK model objects. */
    public static <T> List<T> resultList(Object response, Class<T> itemType) {
        Object data = invoke(invoke(response, "getBody"), "getData");
        return list(data).stream().map(item -> convertTeaModel(item, itemType)).collect(Collectors.toList());
    }

    /** Maps a standard token-paginated AgentCore response to a FunAgent page DTO. */
    public static <T> AgentCorePageResult<T> page(Object response, Class<T> itemType) {
        Object body = invoke(response, "getBody");
        List<?> sourceItems = list(invoke(body, "getItems"));
        List<T> items = sourceItems.stream()
                .map(item -> convertTeaModel(item, itemType))
                .collect(Collectors.toList());
        return AgentCorePageResult.of(
                items,
                (Integer) invoke(body, "getMaxResults"),
                (String) invoke(body, "getNextToken"),
                (Number) invokeOptional(body, "getTotalCount"));
    }

    public static AgentCorePageResult<KnowledgeBaseConnectionResult> knowledgeBasePage(
            Object response) {
        AgentCorePageResult<McpListItemResult> page = page(response, McpListItemResult.class);
        List<KnowledgeBaseConnectionResult> items = page.getItems().stream()
                .map(KnowledgeBaseConnectionResult::from)
                .collect(Collectors.toList());
        return AgentCorePageResult.of(
                items, page.getMaxResults(), page.getNextToken(), page.getTotalCount());
    }

    /** Maps a Tea model that is already available without an AgentCore response envelope. */
    public static <T> T resultModel(Object model, Class<T> resultType) {
        return convertTeaModel(model, resultType);
    }

    private static <T> T build(Object source, Class<T> sdkType) {
        try {
            Method build = sdkType.getMethod("build", Map.class);
            return sdkType.cast(build.invoke(null, MAPPER.convertValue(source, MAP_TYPE)));
        } catch (NoSuchMethodException | IllegalAccessException | InvocationTargetException e) {
            Throwable cause = e instanceof InvocationTargetException && e.getCause() != null
                    ? e.getCause()
                    : e;
            throw new BusinessException(
                    ErrorCode.INVALID_PARAMETER,
                    cause,
                    "invalid AgentCore request for " + sdkType.getSimpleName());
        }
    }

    private static <T> T convertTeaModel(Object source, Class<T> resultType) {
        if (source == null) {
            return null;
        }
        Object value = source instanceof TeaModel ? ((TeaModel) source).toMap() : source;
        return MAPPER.convertValue(value, resultType);
    }

    private static Object invoke(Object target, String methodName) {
        if (target == null) {
            return null;
        }
        try {
            return target.getClass().getMethod(methodName).invoke(target);
        } catch (NoSuchMethodException | IllegalAccessException | InvocationTargetException e) {
            throw new BusinessException(
                    ErrorCode.INTERNAL_ERROR,
                    e,
                    "invalid AgentCore SDK response: missing " + methodName);
        }
    }

    private static Object invokeOptional(Object target, String methodName) {
        if (target == null) {
            return null;
        }
        try {
            return target.getClass().getMethod(methodName).invoke(target);
        } catch (NoSuchMethodException e) {
            return null;
        } catch (IllegalAccessException | InvocationTargetException e) {
            throw new BusinessException(
                    ErrorCode.INTERNAL_ERROR,
                    e,
                    "invalid AgentCore SDK response: cannot call " + methodName);
        }
    }

    private static List<?> list(Object value) {
        return value instanceof List<?> ? (List<?>) value : Collections.emptyList();
    }
}
