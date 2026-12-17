package com.funagent.service.impl;

import com.aliyun.agentcore20260804.models.GetServiceEndpointApiKeyRequest;
import com.funagent.core.exception.BusinessException;
import com.funagent.core.exception.ErrorCode;
import com.funagent.core.security.ContextHolder;
import com.funagent.dto.params.agentcore.chat.AgentChatParam;
import com.funagent.dto.params.agentcore.endpoint.ListServiceEndpointsParam;
import com.funagent.dto.result.agentcore.AgentCorePageResult;
import com.funagent.dto.result.agentcore.agent.AgentSummaryResult;
import com.funagent.dto.result.agentcore.agent.CustomAgentResult;
import com.funagent.dto.result.agentcore.agent.ManagedAgentResult;
import com.funagent.dto.result.agentcore.chat.AgentSessionSummaryPageResult;
import com.funagent.dto.result.agentcore.chat.AgentSessionSummaryResult;
import com.funagent.dto.result.agentcore.chat.ChatMessageResult;
import com.funagent.dto.result.agentcore.chat.LlmSessionPageResult;
import com.funagent.dto.result.agentcore.chat.LlmSessionResult;
import com.funagent.dto.result.agentcore.endpoint.ServiceEndpointApiKeyResult;
import com.funagent.dto.result.agentcore.endpoint.ServiceEndpointListItemResult;
import com.funagent.entity.UserLlmSession;
import com.funagent.mapper.agentcore.AgentCoreDtoMapper;
import com.funagent.repository.UserLlmSessionRepository;
import com.funagent.service.AgentCoreAccessControlService;
import com.funagent.service.AgentCoreAgentAggregationService;
import com.funagent.service.AgentCoreApiService;
import com.funagent.service.AgentCoreConversationService;
import com.funagent.support.enums.AgentCoreResourceType;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Slf4j
@Service
@RequiredArgsConstructor
public class AgentCoreConversationServiceImpl implements AgentCoreConversationService {

    private static final int MAX_PAGE_SIZE = 100;
    private static final int ENDPOINT_PAGE_SIZE = 100;
    private static final String DEFAULT_AGUI_PATH = "/ag-ui/agent";
    private static final String DEFAULT_SESSION_HEADER = "X-AgentCore-Session-ID";
    private static final Set<String> MESSAGE_ROLES =
            Set.of("user", "assistant", "system", "tool");

    private final ContextHolder contextHolder;
    private final ObjectMapper objectMapper;
    private final UserLlmSessionRepository sessionRepository;
    private final AgentCoreAccessControlService accessControlService;
    private final AgentCoreAgentAggregationService agentAggregationService;
    private final AgentCoreApiService agentCoreApiService;

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NEVER)
            .build();

    @Override
    public AgentSessionSummaryPageResult listAgentSummaries(
            String workspaceId, int pageNumber, int pageSize) {
        accessControlService.assertCurrentUserWorkspaceAccess(workspaceId);
        String userId = contextHolder.getUser();
        Page<Object[]> page = sessionRepository.findAgentSessionSummaries(
                userId,
                requireText(workspaceId, "workspaceId"),
                PageRequest.of(normalizePage(pageNumber) - 1, normalizePageSize(pageSize)));
        List<AgentSessionSummaryResult> data = page.getContent().stream()
                .map(row -> AgentSessionSummaryResult.builder()
                        .agentId(stringValue(row, 0))
                        .agentName(stringValue(row, 1))
                        .chatCount(longValue(row, 2))
                        .latestChatTime(epochMillis(value(row, 3)))
                        .build())
                .collect(Collectors.toList());
        return AgentSessionSummaryPageResult.builder()
                .data(data)
                .pageNumber(page.getNumber() + 1)
                .pageSize(page.getSize())
                .total(page.getTotalElements())
                .build();
    }

    @Override
    public LlmSessionPageResult listSessions(
            String workspaceId, String agentId, int pageNumber, int pageSize) {
        assertAgentAccessWithoutType(workspaceId, agentId);
        Page<UserLlmSession> page = sessionRepository
                .findByUserIdAndWorkspaceIdAndAgentIdOrderByUpdatedAtDesc(
                        contextHolder.getUser(),
                        requireText(workspaceId, "workspaceId"),
                        requireText(agentId, "agentId"),
                        PageRequest.of(normalizePage(pageNumber) - 1, normalizePageSize(pageSize)));
        return LlmSessionPageResult.builder()
                .data(page.getContent().stream().map(this::toResult).collect(Collectors.toList()))
                .pageNumber(page.getNumber() + 1)
                .pageSize(page.getSize())
                .total(page.getTotalElements())
                .build();
    }

    @Override
    public LlmSessionResult getSession(String workspaceId, String sessionId) {
        accessControlService.assertCurrentUserWorkspaceAccess(workspaceId);
        UserLlmSession entity = requireOwnedSession(workspaceId, sessionId);
        assertAgentAccessWithoutType(workspaceId, entity.getAgentId());
        return toResult(entity);
    }

    @Override
    public PreparedChat prepareChat(
            String workspaceId, String sessionId, AgentChatParam param) {
        String normalizedWorkspaceId = requireText(workspaceId, "workspaceId");
        String normalizedSessionId = requireText(sessionId, "sessionId");
        if (param == null) {
            throw new BusinessException(ErrorCode.INVALID_PARAMETER, "chat body is required");
        }
        String agentId = requireText(param.getAgentId(), "agentId");
        String runId = requireText(param.getRunId(), "runId");
        List<ChatMessageResult> messages = normalizeMessages(param.getMessages());
        if (messages.isEmpty() || !"user".equals(messages.get(messages.size() - 1).getRole())) {
            throw new BusinessException(
                    ErrorCode.INVALID_PARAMETER, "messages 最后一条必须是 user 消息");
        }

        AgentTarget target = resolveAgentTarget(normalizedWorkspaceId, agentId);
        UpstreamEndpoint endpoint = resolveEndpoint(normalizedWorkspaceId, agentId);
        String userId = contextHolder.getUser();
        saveRequestMessages(
                userId,
                normalizedWorkspaceId,
                agentId,
                target.agentName,
                normalizedSessionId,
                messages);

        Map<String, String> headers = new LinkedHashMap<>(target.protocolHeaders);
        headers.put("Content-Type", "application/json");
        headers.put("Accept", "text/event-stream");
        headers.put(target.sessionHeaderName, normalizedSessionId);
        if (StringUtils.hasText(endpoint.apiKey) && StringUtils.hasText(endpoint.apiKeyName)) {
            headers.put(endpoint.apiKeyName, endpoint.apiKey);
        }
        URI invocationUri = joinPath(endpoint.endpointUri, target.protocolPath);
        String requestBody = buildAguiBody(normalizedSessionId, runId, messages, param.getPromptVariables());
        return new PreparedChat(
                userId,
                normalizedWorkspaceId,
                agentId,
                target.agentName,
                normalizedSessionId,
                runId,
                invocationUri,
                Collections.unmodifiableMap(headers),
                requestBody);
    }

    @Override
    public void streamChat(PreparedChat preparedChat, OutputStream outputStream) {
        HttpRequest.Builder builder = HttpRequest.newBuilder(preparedChat.getInvocationUri())
                .POST(HttpRequest.BodyPublishers.ofString(
                        preparedChat.getRequestBody(), StandardCharsets.UTF_8));
        applyHeaders(builder, preparedChat.getHeaders());
        AguiTextAccumulator accumulator = new AguiTextAccumulator(objectMapper);
        try {
            HttpResponse<InputStream> response =
                    httpClient.send(builder.build(), HttpResponse.BodyHandlers.ofInputStream());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                try (InputStream body = response.body()) {
                    drain(body, 2048);
                }
                writeRunError(outputStream, "Agent 调用失败（HTTP " + response.statusCode() + "）");
                return;
            }
            try (InputStreamReader reader =
                    new InputStreamReader(response.body(), StandardCharsets.UTF_8)) {
                char[] buffer = new char[4096];
                int count;
                while ((count = reader.read(buffer)) >= 0) {
                    if (count == 0) {
                        continue;
                    }
                    String chunk = new String(buffer, 0, count);
                    accumulator.push(chunk);
                    writeToClient(outputStream, chunk.getBytes(StandardCharsets.UTF_8));
                }
                accumulator.finish();
            }
            appendAssistantMessage(preparedChat, accumulator.getContent());
        } catch (ClientDisconnectedException e) {
            log.debug(
                    "Chat stream disconnected workspaceId={}, agentId={}, sessionId={}",
                    preparedChat.getWorkspaceId(),
                    preparedChat.getAgentId(),
                    preparedChat.getSessionId());
        } catch (IOException e) {
            log.warn(
                    "Agent upstream connection failed workspaceId={}, agentId={}, sessionId={}",
                    preparedChat.getWorkspaceId(),
                    preparedChat.getAgentId(),
                    preparedChat.getSessionId(),
                    e);
            writeRunErrorQuietly(outputStream, "Agent 连接失败或响应中断，请稍后重试");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            writeRunErrorQuietly(outputStream, "Agent 调用被中断");
        } catch (Exception e) {
            log.warn(
                    "Chat stream failed workspaceId={}, agentId={}, sessionId={}",
                    preparedChat.getWorkspaceId(),
                    preparedChat.getAgentId(),
                    preparedChat.getSessionId(),
                    e);
            writeRunErrorQuietly(outputStream, "Agent 调用失败，请稍后重试");
        }
    }

    @Override
    public void stopChat(String workspaceId, String sessionId, String runId) {
        String normalizedWorkspaceId = requireText(workspaceId, "workspaceId");
        String normalizedRunId = requireText(runId, "runId");
        accessControlService.assertCurrentUserWorkspaceAccess(normalizedWorkspaceId);
        UserLlmSession session = requireOwnedSession(normalizedWorkspaceId, sessionId);
        AgentTarget target = resolveAgentTarget(normalizedWorkspaceId, session.getAgentId());
        UpstreamEndpoint endpoint = resolveEndpoint(normalizedWorkspaceId, session.getAgentId());
        Map<String, String> headers = new LinkedHashMap<>(target.protocolHeaders);
        headers.put("Content-Type", "application/json");
        headers.put("Accept", "application/json");
        headers.put(target.sessionHeaderName, session.getSessionId());
        if (StringUtils.hasText(endpoint.apiKey) && StringUtils.hasText(endpoint.apiKeyName)) {
            headers.put(endpoint.apiKeyName, endpoint.apiKey);
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("threadId", session.getSessionId());
        body.put("runId", normalizedRunId);
        HttpRequest.Builder builder = HttpRequest.newBuilder(
                        joinPath(joinPath(endpoint.endpointUri, target.protocolPath), "/stop"))
                .timeout(Duration.ofSeconds(15))
                .POST(HttpRequest.BodyPublishers.ofString(writeJson(body), StandardCharsets.UTF_8));
        applyHeaders(builder, headers);
        try {
            HttpResponse<String> response =
                    httpClient.send(builder.build(), HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new BusinessException(
                        ErrorCode.INTERNAL_ERROR,
                        "停止生成失败（HTTP " + response.statusCode() + "）");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, e, "停止生成被中断");
        } catch (IOException e) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, e, "无法连接 Agent");
        }
    }

    private AgentTarget resolveAgentTarget(String workspaceId, String agentId) {
        accessControlService.assertCurrentUserWorkspaceAccess(workspaceId);
        AgentSummaryResult summary = agentAggregationService.listAll(workspaceId, null).stream()
                .filter(item -> agentId.equals(item.getAgentId()))
                .findFirst()
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "Agent", agentId));
        AgentCoreResourceType resourceType = AgentCoreResourceType.parse(summary.getType());
        if (resourceType == AgentCoreResourceType.EXTERNAL_AGENT) {
            throw new BusinessException(
                    ErrorCode.INVALID_REQUEST, "ExternalAgent 暂不支持 FunAgent 对话");
        }
        accessControlService.assertCurrentUserResourceAccess(workspaceId, resourceType, agentId);

        if (resourceType == AgentCoreResourceType.MANAGED_AGENT) {
            ManagedAgentResult detail = AgentCoreDtoMapper.result(
                    agentCoreApiService.getManagedAgent(workspaceId, agentId),
                    ManagedAgentResult.class);
            return new AgentTarget(
                    firstText(detail.getName(), summary.getName(), agentId),
                    DEFAULT_AGUI_PATH,
                    Collections.emptyMap(),
                    managedSessionHeader(detail));
        }
        CustomAgentResult detail = AgentCoreDtoMapper.result(
                agentCoreApiService.getCustomAgent(workspaceId, agentId),
                CustomAgentResult.class);
        CustomAgentResult.Protocol protocol = Optional.ofNullable(detail.getProtocol())
                .orElseGet(Collections::emptyList)
                .stream()
                .filter(item -> "agui".equalsIgnoreCase(item.getType()))
                .findFirst()
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.INVALID_REQUEST, "该 Agent 未配置 AG-UI 协议"));
        String protocolPath = Optional.ofNullable(protocol.getPaths())
                .orElseGet(Collections::emptyList)
                .stream()
                .map(CustomAgentResult.ProtocolPaths::getName)
                .filter(StringUtils::hasText)
                .findFirst()
                .orElse(DEFAULT_AGUI_PATH);
        Map<String, String> protocolHeaders = Optional.ofNullable(protocol.getHeaders())
                .orElseGet(Collections::emptyMap)
                .entrySet()
                .stream()
                .filter(entry -> StringUtils.hasText(entry.getKey())
                        && StringUtils.hasText(entry.getValue())
                        && !isRestrictedHeader(entry.getKey()))
                .collect(Collectors.toMap(
                        entry -> entry.getKey().trim(),
                        entry -> entry.getValue().trim(),
                        (left, right) -> right,
                        LinkedHashMap::new));
        return new AgentTarget(
                firstText(detail.getName(), summary.getName(), agentId),
                protocolPath,
                protocolHeaders,
                customSessionHeader(detail));
    }

    private void assertAgentAccessWithoutType(String workspaceId, String agentId) {
        String normalizedWorkspaceId = requireText(workspaceId, "workspaceId");
        String normalizedAgentId = requireText(agentId, "agentId");
        accessControlService.assertCurrentUserWorkspaceAccess(normalizedWorkspaceId);
        if (accessControlService.hasCurrentUserAllResourceAccess(normalizedWorkspaceId)) {
            return;
        }
        Set<String> allowed = new LinkedHashSet<>(accessControlService
                .getCurrentUserEffectiveResourceIds(
                        normalizedWorkspaceId, AgentCoreResourceType.MANAGED_AGENT));
        allowed.addAll(accessControlService.getCurrentUserEffectiveResourceIds(
                normalizedWorkspaceId, AgentCoreResourceType.CUSTOM_AGENT));
        if (!allowed.contains(normalizedAgentId)) {
            throw new BusinessException(
                    ErrorCode.FORBIDDEN, "未获得 Agent 权限：" + normalizedAgentId);
        }
    }

    private UpstreamEndpoint resolveEndpoint(String workspaceId, String agentId) {
        List<ServiceEndpointListItemResult> endpoints = new ArrayList<>();
        Set<String> seenTokens = new LinkedHashSet<>();
        String nextToken = null;
        do {
            ListServiceEndpointsParam param = new ListServiceEndpointsParam();
            param.setAgentId(agentId);
            param.setMaxResults(ENDPOINT_PAGE_SIZE);
            param.setNextToken(nextToken);
            AgentCorePageResult<ServiceEndpointListItemResult> page = AgentCoreDtoMapper.page(
                    agentCoreApiService.listServiceEndpoints(
                            workspaceId, AgentCoreDtoMapper.toSdk(param)),
                    ServiceEndpointListItemResult.class);
            endpoints.addAll(page.getItems());
            nextToken = trimToNull(page.getNextToken());
            if (nextToken != null && !seenTokens.add(nextToken)) {
                throw new BusinessException(
                        ErrorCode.INTERNAL_ERROR, "ServiceEndpoint 分页令牌重复");
            }
        } while (nextToken != null);

        ServiceEndpointListItemResult selected = endpoints.stream()
                .filter(item -> item.getTarget() != null
                        && agentId.equals(item.getTarget().getAgentId())
                        && !"DELETING".equalsIgnoreCase(item.getStatus()))
                .min(Comparator.comparingInt(this::endpointRank))
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.NOT_FOUND, "ServiceEndpoint", agentId));
        if (!"READY".equalsIgnoreCase(selected.getStatus())) {
            throw new BusinessException(
                    ErrorCode.CONFLICT, "Agent 的访问入口尚未就绪");
        }
        URI endpointUri = Optional.ofNullable(selected.getAccessUrls())
                .orElseGet(Collections::emptyList)
                .stream()
                .filter(item -> StringUtils.hasText(item.getUrl()))
                .min(Comparator.comparingInt(this::accessUrlRank))
                .map(ServiceEndpointListItemResult.AccessUrls::getUrl)
                .map(this::validatedEndpointUri)
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.NOT_FOUND, "ServiceEndpointUrl", selected.getServiceEndpointId()));

        String apiKey = null;
        String apiKeyName = null;
        if (selected.getAuthentication() != null
                && "API_KEY".equalsIgnoreCase(selected.getAuthentication().getType())) {
            ServiceEndpointApiKeyResult credential = AgentCoreDtoMapper.result(
                    agentCoreApiService.getServiceEndpointApiKey(
                            workspaceId,
                            selected.getServiceEndpointId(),
                            new GetServiceEndpointApiKeyRequest()),
                    ServiceEndpointApiKeyResult.class);
            apiKey = credential.getApiKey();
            apiKeyName = credential.getApiKeyName();
            if (!StringUtils.hasText(apiKey) || !StringUtils.hasText(apiKeyName)) {
                throw new BusinessException(
                        ErrorCode.INTERNAL_ERROR, "ServiceEndpoint 鉴权信息不完整");
            }
        }
        return new UpstreamEndpoint(endpointUri, apiKeyName, apiKey);
    }

    private int endpointRank(ServiceEndpointListItemResult endpoint) {
        int rank = 0;
        if (!"READY".equalsIgnoreCase(endpoint.getStatus())) {
            rank += 100;
        }
        if (!"DEFAULT".equalsIgnoreCase(endpoint.getEndpointType())) {
            rank += 10;
        }
        if (endpoint.getTarget() == null
                || !"latest".equalsIgnoreCase(endpoint.getTarget().getAgentVersion())) {
            rank += 1;
        }
        return rank;
    }

    private int accessUrlRank(ServiceEndpointListItemResult.AccessUrls accessUrl) {
        int rank = 0;
        if (!"READY".equalsIgnoreCase(accessUrl.getStatus())) {
            rank += 10;
        }
        if (!"INTERNET".equalsIgnoreCase(accessUrl.getAccessType())) {
            rank += 1;
        }
        return rank;
    }

    private URI validatedEndpointUri(String raw) {
        try {
            URI uri = URI.create(raw.trim());
            if (!"https".equalsIgnoreCase(uri.getScheme()) || !StringUtils.hasText(uri.getHost())) {
                throw new IllegalArgumentException("only HTTPS endpoints are supported");
            }
            return uri;
        } catch (IllegalArgumentException e) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST, e, "Agent 访问地址无效");
        }
    }

    private String buildAguiBody(
            String sessionId, String runId, List<ChatMessageResult> messages,
            Map<String, String> promptVariables) {
        List<Map<String, Object>> items = new ArrayList<>();
        for (int i = 0; i < messages.size(); i++) {
            ChatMessageResult message = messages.get(i);
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", sessionId + "-" + i);
            item.put("role", message.getRole());
            item.put("content", message.getContent());
            items.add(item);
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("threadId", sessionId);
        body.put("runId", runId);
        body.put("messages", items);
        body.put("tools", Collections.emptyList());
        body.put("context", Collections.emptyList());
        body.put("state", Collections.emptyMap());
        Map<String, String> overrides = new LinkedHashMap<>();
        if (promptVariables != null) {
            promptVariables.forEach((name, value) -> {
                if (StringUtils.hasText(name) && StringUtils.hasText(value)) {
                    overrides.put(name, value.trim());
                }
            });
        }
        body.put("forwardedProps", overrides.isEmpty()
                ? Collections.emptyMap() : Map.of("system_prompt_vars", overrides));
        return writeJson(body);
    }

    private List<ChatMessageResult> normalizeMessages(List<AgentChatParam.Message> source) {
        if (source == null || source.isEmpty()) {
            throw new BusinessException(ErrorCode.INVALID_PARAMETER, "messages 不能为空");
        }
        long now = System.currentTimeMillis();
        List<ChatMessageResult> result = new ArrayList<>(source.size());
        for (AgentChatParam.Message message : source) {
            if (message == null) {
                throw new BusinessException(ErrorCode.INVALID_PARAMETER, "message 不能为空");
            }
            String role = requireText(message.getRole(), "message.role").toLowerCase(Locale.ROOT);
            if (!MESSAGE_ROLES.contains(role)) {
                throw new BusinessException(
                        ErrorCode.INVALID_PARAMETER, "不支持的消息角色：" + role);
            }
            String content = requireText(message.getContent(), "message.content");
            result.add(ChatMessageResult.builder()
                    .role(role)
                    .content(content)
                    .startTime(message.getStartTime() == null ? now : message.getStartTime())
                    .endTime(message.getEndTime() == null ? now : message.getEndTime())
                    .build());
        }
        return result;
    }

    private void saveRequestMessages(
            String userId,
            String workspaceId,
            String agentId,
            String agentName,
            String sessionId,
            List<ChatMessageResult> messages) {
        LocalDateTime now = LocalDateTime.now();
        UserLlmSession entity = sessionRepository
                .findByUserIdAndWorkspaceIdAndAgentIdAndSessionId(
                        userId, workspaceId, agentId, sessionId)
                .orElseGet(() -> UserLlmSession.builder()
                        .userId(userId)
                        .workspaceId(workspaceId)
                        .agentId(agentId)
                        .sessionId(sessionId)
                        .createdAt(now)
                        .startTime(now)
                        .build());
        entity.setAgentName(agentName);
        entity.setMessages(writeJson(messages));
        entity.setUpdatedAt(now);
        sessionRepository.save(entity);
    }

    private void appendAssistantMessage(PreparedChat preparedChat, String assistantContent) {
        if (!StringUtils.hasText(assistantContent)) {
            return;
        }
        UserLlmSession entity = sessionRepository
                .findByUserIdAndWorkspaceIdAndAgentIdAndSessionId(
                        preparedChat.getUserId(),
                        preparedChat.getWorkspaceId(),
                        preparedChat.getAgentId(),
                        preparedChat.getSessionId())
                .orElse(null);
        if (entity == null) {
            return;
        }
        List<ChatMessageResult> messages = readMessages(entity.getMessages());
        long now = System.currentTimeMillis();
        messages.add(ChatMessageResult.builder()
                .role("assistant")
                .content(assistantContent)
                .startTime(now)
                .endTime(now)
                .build());
        entity.setMessages(writeJson(messages));
        entity.setEndTime(LocalDateTime.now());
        entity.setUpdatedAt(LocalDateTime.now());
        sessionRepository.save(entity);
    }

    private UserLlmSession requireOwnedSession(String workspaceId, String sessionId) {
        return sessionRepository
                .findByUserIdAndWorkspaceIdAndSessionId(
                        contextHolder.getUser(),
                        requireText(workspaceId, "workspaceId"),
                        requireText(sessionId, "sessionId"))
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.NOT_FOUND, "LlmSession", sessionId));
    }

    private LlmSessionResult toResult(UserLlmSession entity) {
        List<ChatMessageResult> messages = readMessages(entity.getMessages());
        String firstInput = messages.stream()
                .filter(message -> "user".equals(message.getRole()))
                .map(ChatMessageResult::getContent)
                .filter(StringUtils::hasText)
                .findFirst()
                .orElse("会话");
        return LlmSessionResult.builder()
                .id(entity.getId())
                .workspaceId(entity.getWorkspaceId())
                .agentId(entity.getAgentId())
                .agentName(entity.getAgentName())
                .sessionId(entity.getSessionId())
                .firstInput(firstInput)
                .startTime(epochMillis(entity.getStartTime()))
                .endTime(epochMillis(entity.getEndTime()))
                .createdAt(epochMillis(entity.getCreatedAt()))
                .updatedAt(epochMillis(entity.getUpdatedAt()))
                .messages(messages)
                .build();
    }

    private List<ChatMessageResult> readMessages(String json) {
        if (!StringUtils.hasText(json)) {
            return new ArrayList<>();
        }
        try {
            return objectMapper.readValue(
                    json, new TypeReference<List<ChatMessageResult>>() {});
        } catch (IOException e) {
            log.warn("Failed to parse stored conversation messages", e);
            return new ArrayList<>();
        }
    }

    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (IOException e) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, e, "序列化对话数据失败");
        }
    }

    private void writeRunError(OutputStream outputStream, String message) throws IOException {
        Map<String, Object> event = new LinkedHashMap<>();
        event.put("type", "RUN_ERROR");
        event.put("message", message);
        // The upstream may have ended in the middle of a data line or frame.
        // End that incomplete frame before sending an independently parseable error event.
        String frame = "\n\nevent: RUN_ERROR\ndata: " + writeJson(event) + "\n\n";
        writeToClient(outputStream, frame.getBytes(StandardCharsets.UTF_8));
    }

    /** Classify disconnects by the failing I/O boundary, not by exception message text. */
    private static void writeToClient(OutputStream outputStream, byte[] frame)
            throws ClientDisconnectedException {
        try {
            outputStream.write(frame);
            outputStream.flush();
        } catch (IOException e) {
            throw new ClientDisconnectedException(e);
        }
    }

    private void writeRunErrorQuietly(OutputStream outputStream, String message) {
        try {
            writeRunError(outputStream, message);
        } catch (Exception ignored) {
            // The client may already have disconnected.
        }
    }

    private static void applyHeaders(HttpRequest.Builder builder, Map<String, String> headers) {
        headers.forEach((name, value) -> {
            if (StringUtils.hasText(name) && StringUtils.hasText(value) && !isRestrictedHeader(name)) {
                builder.header(name.trim(), value.trim());
            }
        });
    }

    private static boolean isRestrictedHeader(String name) {
        String normalized = name.trim().toLowerCase(Locale.ROOT);
        return "host".equals(normalized)
                || "content-length".equals(normalized)
                || "connection".equals(normalized)
                || "transfer-encoding".equals(normalized);
    }

    private static URI joinPath(URI base, String path) {
        String baseText = base.toString().replaceAll("/+$", "");
        String normalizedPath = StringUtils.hasText(path)
                ? (path.startsWith("/") ? path : "/" + path)
                : "";
        if (StringUtils.hasText(normalizedPath) && baseText.endsWith(normalizedPath)) {
            return URI.create(baseText);
        }
        return URI.create(baseText + normalizedPath);
    }

    private static String managedSessionHeader(ManagedAgentResult detail) {
        if (detail.getRuntime() != null
                && detail.getRuntime().getSessionPolicy() != null
                && "ISOLATED_HEADER_FIELD".equalsIgnoreCase(
                        detail.getRuntime().getSessionPolicy().getType())
                && StringUtils.hasText(detail.getRuntime().getSessionPolicy().getHeaderName())) {
            return detail.getRuntime().getSessionPolicy().getHeaderName().trim();
        }
        return DEFAULT_SESSION_HEADER;
    }

    private static String customSessionHeader(CustomAgentResult detail) {
        if (detail.getRuntime() != null
                && detail.getRuntime().getSessionPolicy() != null
                && "ISOLATED_HEADER_FIELD".equalsIgnoreCase(
                        detail.getRuntime().getSessionPolicy().getType())
                && StringUtils.hasText(detail.getRuntime().getSessionPolicy().getHeaderName())) {
            return detail.getRuntime().getSessionPolicy().getHeaderName().trim();
        }
        return DEFAULT_SESSION_HEADER;
    }

    private static int normalizePage(int pageNumber) {
        return Math.max(1, pageNumber);
    }

    private static int normalizePageSize(int pageSize) {
        return Math.max(1, Math.min(MAX_PAGE_SIZE, pageSize));
    }

    private static String requireText(String value, String field) {
        if (!StringUtils.hasText(value)) {
            throw new BusinessException(ErrorCode.INVALID_PARAMETER, field + " 不能为空");
        }
        return value.trim();
    }

    private static String firstText(String... values) {
        for (String value : values) {
            if (StringUtils.hasText(value)) {
                return value.trim();
            }
        }
        return null;
    }

    private static String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private static Object value(Object[] row, int index) {
        return row != null && index >= 0 && index < row.length ? row[index] : null;
    }

    private static String stringValue(Object[] row, int index) {
        Object value = value(row, index);
        return value == null ? null : String.valueOf(value);
    }

    private static Long longValue(Object[] row, int index) {
        Object value = value(row, index);
        return value instanceof Number ? ((Number) value).longValue() : null;
    }

    private static Long epochMillis(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Timestamp) {
            return ((Timestamp) value).getTime();
        }
        if (value instanceof LocalDateTime) {
            return epochMillis((LocalDateTime) value);
        }
        if (value instanceof Instant) {
            return ((Instant) value).toEpochMilli();
        }
        return null;
    }

    private static Long epochMillis(LocalDateTime value) {
        return value == null
                ? null
                : value.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
    }

    private static void drain(InputStream input, int maxBytes) throws IOException {
        byte[] buffer = new byte[Math.min(1024, maxBytes)];
        int remaining = maxBytes;
        while (remaining > 0) {
            int count = input.read(buffer, 0, Math.min(buffer.length, remaining));
            if (count < 0) {
                return;
            }
            remaining -= count;
        }
    }

    private static final class AgentTarget {

        private final String agentName;
        private final String protocolPath;
        private final Map<String, String> protocolHeaders;
        private final String sessionHeaderName;

        private AgentTarget(
                String agentName,
                String protocolPath,
                Map<String, String> protocolHeaders,
                String sessionHeaderName) {
            this.agentName = agentName;
            this.protocolPath = protocolPath;
            this.protocolHeaders = protocolHeaders;
            this.sessionHeaderName = sessionHeaderName;
        }
    }

    private static final class ClientDisconnectedException extends IOException {

        private static final long serialVersionUID = 1L;

        private ClientDisconnectedException(IOException cause) {
            super(cause);
        }
    }

    private static final class UpstreamEndpoint {

        private final URI endpointUri;
        private final String apiKeyName;
        private final String apiKey;

        private UpstreamEndpoint(URI endpointUri, String apiKeyName, String apiKey) {
            this.endpointUri = endpointUri;
            this.apiKeyName = apiKeyName;
            this.apiKey = apiKey;
        }
    }

    private static final class AguiTextAccumulator {

        private final ObjectMapper objectMapper;
        private final StringBuilder lineBuffer = new StringBuilder();
        private final List<String> frameLines = new ArrayList<>();
        private final StringBuilder content = new StringBuilder();

        private AguiTextAccumulator(ObjectMapper objectMapper) {
            this.objectMapper = objectMapper;
        }

        private void push(String chunk) {
            lineBuffer.append(chunk);
            int newline;
            while ((newline = lineBuffer.indexOf("\n")) >= 0) {
                String line = lineBuffer.substring(0, newline);
                lineBuffer.delete(0, newline + 1);
                if (line.endsWith("\r")) {
                    line = line.substring(0, line.length() - 1);
                }
                if (line.isEmpty()) {
                    emitFrame();
                } else if (!line.startsWith(":")) {
                    frameLines.add(line);
                }
            }
        }

        private void finish() {
            if (lineBuffer.length() > 0) {
                frameLines.add(lineBuffer.toString());
                lineBuffer.setLength(0);
            }
            emitFrame();
        }

        private void emitFrame() {
            if (frameLines.isEmpty()) {
                return;
            }
            List<String> dataLines = frameLines.stream()
                    .filter(line -> line.startsWith("data:"))
                    .map(line -> line.substring(5).trim())
                    .collect(Collectors.toList());
            frameLines.clear();
            if (dataLines.isEmpty()) {
                return;
            }
            try {
                JsonNode node = objectMapper.readTree(String.join("\n", dataLines));
                String type = node.path("type").asText();
                if ("TEXT_MESSAGE_CONTENT".equals(type) && node.path("delta").isTextual()) {
                    content.append(node.path("delta").asText());
                }
            } catch (Exception ignored) {
                // Ignore non-JSON heartbeat or protocol extension events.
            }
        }

        private String getContent() {
            return content.toString();
        }
    }
}
