package com.funagent.service.impl;

import static com.funagent.mapper.agentcore.AgentCoreDtoMapper.resultModel;

import com.aliyun.tea.TeaException;
import com.aliyun.tea.TeaModel;
import com.aliyun.eventbridge20200401.models.*;
import com.aliyun.teautil.models.RuntimeOptions;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.funagent.client.EventBridgeClientFactory;
import com.funagent.core.exception.BusinessException;
import com.funagent.core.exception.ErrorCode;
import com.funagent.dto.params.agentcore.knowledgebasesource.*;
import com.funagent.dto.result.agentcore.AgentCorePageResult;
import com.funagent.dto.result.agentcore.knowledgebasesource.*;
import com.funagent.service.KnowledgeBaseSourceApi;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import org.springframework.stereotype.Service;

/** OSS and Feishu sources targeting exactly one workspace and native knowledge base. */
@Service
@RequiredArgsConstructor
public class KnowledgeBaseSourceSdkApi implements KnowledgeBaseSourceApi {
    private final EventBridgeClientFactory clientFactory;
    private final ObjectMapper objectMapper;
    private static final TypeReference<Map<String, Object>> MAP = new TypeReference<>() {};

    @Override
    @SneakyThrows
    public CreateKnowledgeBaseSourceResult createSource(String workspaceId, String knowledgeBaseId,
            CreateKnowledgeBaseSourceParam request) {
        Map<String, Object> body = configuration(workspaceId, knowledgeBaseId, request);
        tags(body, workspaceId, knowledgeBaseId);
        body.put("EventStreamingName", request.getEventStreamingName());
        var response = clientFactory.requireClient().createEventStreamingWithOptions(
                TeaModel.build(body, new CreateEventStreamingRequest()), runtime());
        assertSuccess(response.getBody(), response.getStatusCode());
        return resultModel(response.getBody().getData(), CreateKnowledgeBaseSourceResult.class);
    }

    @Override
    @SneakyThrows
    public AgentCorePageResult<KnowledgeBaseSourceResult> listSources(String workspaceId, String knowledgeBaseId,
            ListKnowledgeBaseSourcesParam request) {
        Map<String, Object> body = new LinkedHashMap<>();
        if (request.getMaxResults() != null) body.put("Limit", request.getMaxResults());
        if (request.getNextToken() != null) body.put("NextToken", request.getNextToken());
        if (request.getNamePrefix() != null) body.put("NamePrefix", request.getNamePrefix());
        tags(body, workspaceId, knowledgeBaseId);
        var response = clientFactory.requireClient().listEventStreamingsWithOptions(
                TeaModel.build(body, new ListEventStreamingsRequest()), runtime());
        assertSuccess(response.getBody(), response.getStatusCode());
        var data = response.getBody().getData();
        List<KnowledgeBaseSourceResult> items = data.getEventStreamings().stream()
                .map(item -> resultModel(item, KnowledgeBaseSourceResult.class)).toList();
        List<KnowledgeBaseSourceResult> scoped = items.stream()
                .filter(item -> belongsTo(item, workspaceId, knowledgeBaseId)).toList();
        return AgentCorePageResult.of(scoped, request.getMaxResults(), data.getNextToken(),
                scoped.size() == items.size() ? data.getTotal() : null);
    }

    @Override
    @SneakyThrows
    public KnowledgeBaseSourceResult getSource(String workspaceId, String knowledgeBaseId, String sourceName) {
        var response = clientFactory.requireClient().getEventStreamingWithOptions(
                new GetEventStreamingRequest().setEventStreamingName(sourceName), runtime());
        assertSuccess(response.getBody(), response.getStatusCode());
        KnowledgeBaseSourceResult result = resultModel(response.getBody().getData(),
                KnowledgeBaseSourceResult.class);
        if (!belongsTo(result, workspaceId, knowledgeBaseId)) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "知识库来源", sourceName);
        }
        return result;
    }

    @Override
    @SneakyThrows
    public void updateSource(String workspaceId, String knowledgeBaseId, String sourceName,
            UpdateKnowledgeBaseSourceParam request) {
        getSource(workspaceId, knowledgeBaseId, sourceName);
        Map<String, Object> body = configuration(workspaceId, knowledgeBaseId, request);
        body.put("EventStreamingName", sourceName);
        var response = clientFactory.requireClient().updateEventStreamingWithOptions(
                TeaModel.build(body, new UpdateEventStreamingRequest()), runtime());
        assertSuccess(response.getBody(), response.getStatusCode());
    }

    @Override
    @SneakyThrows
    public void startSource(String workspaceId, String knowledgeBaseId, String sourceName) {
        getSource(workspaceId, knowledgeBaseId, sourceName);
        var response = clientFactory.requireClient().startEventStreamingWithOptions(
                new StartEventStreamingRequest().setEventStreamingName(sourceName), runtime());
        assertSuccess(response.getBody(), response.getStatusCode());
    }

    @Override
    @SneakyThrows
    public void pauseSource(String workspaceId, String knowledgeBaseId, String sourceName) {
        getSource(workspaceId, knowledgeBaseId, sourceName);
        var response = clientFactory.requireClient().pauseEventStreamingWithOptions(
                new PauseEventStreamingRequest().setEventStreamingName(sourceName), runtime());
        assertSuccess(response.getBody(), response.getStatusCode());
    }

    @Override
    @SneakyThrows
    public void deleteSource(String workspaceId, String knowledgeBaseId, String sourceName) {
        getSource(workspaceId, knowledgeBaseId, sourceName);
        var response = clientFactory.requireClient().deleteEventStreamingWithOptions(
                new DeleteEventStreamingRequest().setEventStreamingName(sourceName), runtime());
        assertSuccess(response.getBody(), response.getStatusCode());
    }

    private static boolean belongsTo(KnowledgeBaseSourceResult source, String workspaceId, String knowledgeBaseId) {
        if (source.getSink() == null) return false;
        var sink = source.getSink().getSinkAgentCoreKnowledgeBaseParameters();
        return sink != null && Objects.equals(workspaceId, sink.getWorkspaceId())
                && Objects.equals(knowledgeBaseId, sink.getKnowledgeBaseId());
    }

    private Map<String, Object> configuration(String workspaceId, String knowledgeBaseId,
            KnowledgeBaseSourceConfig request) {
        Map<String, Object> body = new LinkedHashMap<>();
        if (request.getDescription() != null) body.put("Description", request.getDescription());
        body.put("FilterPattern", request.getFilterPattern());
        body.put("Source", rpc(objectMapper.convertValue(request.getSource(), MAP)));
        body.put("Sink", Map.of("SinkAgentCoreKnowledgeBaseParameters",
                Map.of("WorkspaceId", workspaceId, "KnowledgeBaseId", knowledgeBaseId,
                        "RoleName", request.getRoleName())));
        body.put("RunOptions", request.getRunOptions() == null
                ? Map.of("ErrorsTolerance", "NONE")
                : rpc(objectMapper.convertValue(request.getRunOptions(), MAP)));
        return body;
    }

    private static void tags(Map<String, Object> body, String workspaceId, String knowledgeBaseId) {
        body.put("Tags", List.of(Map.of("Key", "agentcore:workspaceId", "Value", workspaceId),
                Map.of("Key", "agentcore:knowledgeBaseId", "Value", knowledgeBaseId)));
    }

    private static Object rpc(Object value) {
        if (value instanceof Map<?, ?> values) {
            Map<String, Object> result = new LinkedHashMap<>();
            values.forEach((key, item) -> {
                String name = (String) key;
                result.put(Character.toUpperCase(name.charAt(0)) + name.substring(1), rpc(item));
            });
            return result;
        }
        if (value instanceof List<?> values) return values.stream().map(KnowledgeBaseSourceSdkApi::rpc).toList();
        return value;
    }

    private static RuntimeOptions runtime() { return new RuntimeOptions().setAutoretry(false); }

    private static void assertSuccess(TeaModel body, Integer statusCode) {
        Map<String, Object> response = body.toMap();
        if (Boolean.FALSE.equals(response.get("Success"))) {
            Map<String, Object> error = new LinkedHashMap<>();
            error.put("code", response.get("Code"));
            error.put("message", response.get("Message"));
            Map<String, Object> data = new LinkedHashMap<>(response);
            data.put("statusCode", statusCode);
            error.put("data", data);
            throw new TeaException(error);
        }
    }
}
