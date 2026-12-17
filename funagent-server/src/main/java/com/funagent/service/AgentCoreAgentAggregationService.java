package com.funagent.service;

import com.aliyun.agentcore20260804.models.ListCustomAgentsRequest;
import com.aliyun.agentcore20260804.models.ListCustomAgentsResponse;
import com.aliyun.agentcore20260804.models.ListExternalAgentsRequest;
import com.aliyun.agentcore20260804.models.ListExternalAgentsResponse;
import com.aliyun.agentcore20260804.models.ListManagedAgentsRequest;
import com.aliyun.agentcore20260804.models.ListManagedAgentsResponse;
import com.aliyun.tea.TeaModel;
import com.funagent.core.exception.BusinessException;
import com.funagent.core.exception.ErrorCode;
import com.funagent.dto.result.agentcore.agent.AgentSummaryResult;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;

/** Builds the public all-Agent view from the three public AgentCore list operations. */
@Service
public class AgentCoreAgentAggregationService {

    private static final int FULL_FETCH_PAGE_SIZE = 100;

    private static final Comparator<AgentSummaryResult> AGENT_ORDER = Comparator
            .comparing(
                    AgentSummaryResult::getUpdatedAt,
                    Comparator.nullsLast(Comparator.reverseOrder()))
            .thenComparing(
                    AgentSummaryResult::getAgentId,
                    Comparator.nullsLast(Comparator.naturalOrder()));

    private final AgentCoreApiService agentCoreApiService;

    public AgentCoreAgentAggregationService(AgentCoreApiService agentCoreApiService) {
        this.agentCoreApiService = agentCoreApiService;
    }

    /**
     * Exhausts the AgentCore cursors for the requested Agent type(s). This method deliberately has
     * no business page-count limit so ListAllAgents keeps true full-fetch semantics. Repeated
     * cursors are rejected to prevent an upstream pagination loop.
     */
    public List<AgentSummaryResult> listAll(String workspaceId, String requestedType) {
        List<AgentType> types = resolveAgentTypes(requestedType);
        List<AgentSummaryResult> result = new ArrayList<>();
        for (AgentType type : types) {
            result.addAll(fetchAllPages(workspaceId, type));
        }
        result.sort(AGENT_ORDER);
        return result;
    }

    private List<AgentSummaryResult> fetchAllPages(String workspaceId, AgentType type) {
        List<AgentSummaryResult> result = new ArrayList<>();
        Set<String> seenNextTokens = new HashSet<>();
        String pageToken = null;
        while (true) {
            StreamPage page = fetch(workspaceId, pageToken, FULL_FETCH_PAGE_SIZE, type);
            result.addAll(page.items);
            String nextToken = normalizeToken(page.nextToken);
            if (nextToken == null) {
                break;
            }
            if (!seenNextTokens.add(nextToken)) {
                throw new BusinessException(
                        ErrorCode.INTERNAL_ERROR,
                        "AgentCore returned a repeated " + type.value + " nextToken");
            }
            pageToken = nextToken;
        }
        return result;
    }

    private static List<AgentType> resolveAgentTypes(String requestedType) {
        if (requestedType == null || requestedType.trim().isEmpty()) {
            return List.of(AgentType.MANAGED, AgentType.CUSTOM, AgentType.EXTERNAL);
        }
        String normalized = requestedType.trim().replace("-", "").replace("_", "");
        for (AgentType type : AgentType.values()) {
            if (type.value.replace("_", "").equalsIgnoreCase(normalized)
                    || type.name().replace("_", "").equalsIgnoreCase(normalized)) {
                return List.of(type);
            }
        }
        throw new BusinessException(
                ErrorCode.INVALID_PARAMETER,
                "agentType 无效，可选值：ManagedAgent,CustomAgent,ExternalAgent");
    }

    private static String normalizeToken(String token) {
        return token == null || token.trim().isEmpty() ? null : token.trim();
    }

    private StreamPage fetch(
            String workspaceId, String pageToken, int maxResults, AgentType type) {
        switch (type) {
            case MANAGED:
                return fetchManaged(workspaceId, pageToken, maxResults);
            case CUSTOM:
                return fetchCustom(workspaceId, pageToken, maxResults);
            case EXTERNAL:
                return fetchExternal(workspaceId, pageToken, maxResults);
            default:
                throw new IllegalStateException("Unsupported Agent type " + type);
        }
    }

    private StreamPage fetchManaged(String workspaceId, String pageToken, int maxResults) {
        ListManagedAgentsResponse response = agentCoreApiService.listManagedAgents(
                workspaceId,
                new ListManagedAgentsRequest()
                        .setMaxResults(maxResults)
                        .setNextToken(pageToken));
        List<TeaModel> items = response.getBody() == null || response.getBody().getItems() == null
                ? List.of()
                : new ArrayList<>(response.getBody().getItems());
        String upstreamNext = response.getBody() == null ? null : response.getBody().getNextToken();
        return new StreamPage(summaries(items, AgentType.MANAGED.value), upstreamNext);
    }

    private StreamPage fetchCustom(String workspaceId, String pageToken, int maxResults) {
        ListCustomAgentsResponse response = agentCoreApiService.listCustomAgents(
                workspaceId,
                new ListCustomAgentsRequest()
                        .setMaxResults(maxResults)
                        .setNextToken(pageToken));
        List<TeaModel> items = response.getBody() == null || response.getBody().getItems() == null
                ? List.of()
                : new ArrayList<>(response.getBody().getItems());
        String upstreamNext = response.getBody() == null ? null : response.getBody().getNextToken();
        return new StreamPage(summaries(items, AgentType.CUSTOM.value), upstreamNext);
    }

    private StreamPage fetchExternal(String workspaceId, String pageToken, int maxResults) {
        ListExternalAgentsResponse response = agentCoreApiService.listExternalAgents(
                workspaceId,
                new ListExternalAgentsRequest()
                        .setMaxResults(maxResults)
                        .setNextToken(pageToken));
        List<TeaModel> items = response.getBody() == null || response.getBody().getItems() == null
                ? List.of()
                : new ArrayList<>(response.getBody().getItems());
        String upstreamNext = response.getBody() == null ? null : response.getBody().getNextToken();
        return new StreamPage(summaries(items, AgentType.EXTERNAL.value), upstreamNext);
    }

    private static List<AgentSummaryResult> summaries(List<TeaModel> source, String type) {
        List<AgentSummaryResult> result = new ArrayList<>(source.size());
        for (TeaModel model : source) {
            Map<String, Object> raw = model.toMap();
            result.add(AgentSummaryResult.builder()
                    .agentId(stringValue(raw, "agentId"))
                    .type(type)
                    .name(stringValue(raw, "name"))
                    .description(stringValue(raw, "description"))
                    .status(stringValue(raw, "status"))
                    .latestSpecVersion(longValue(raw, "latestSpecVersion"))
                    .createMode(stringValue(raw, "createMode"))
                    .runtime(stringValue(raw, "runtime"))
                    .deployType(stringValue(raw, "deployType"))
                    .createdAt(stringValue(raw, "createdAt"))
                    .updatedAt(stringValue(raw, "updatedAt"))
                    .build());
        }
        result.sort(AGENT_ORDER);
        return result;
    }

    private static String stringValue(Map<String, Object> item, String key) {
        Object value = item.get(key);
        return value == null ? null : String.valueOf(value);
    }

    private static Long longValue(Map<String, Object> item, String key) {
        Object value = item.get(key);
        return value instanceof Number ? ((Number) value).longValue() : null;
    }

    private enum AgentType {
        MANAGED("ManagedAgent"),
        CUSTOM("CustomAgent"),
        EXTERNAL("ExternalAgent");

        private final String value;

        AgentType(String value) {
            this.value = value;
        }
    }

    private static final class StreamPage {
        private final List<AgentSummaryResult> items;
        private final String nextToken;

        private StreamPage(List<AgentSummaryResult> items, String nextToken) {
            this.items = items;
            this.nextToken = nextToken;
        }
    }
}
