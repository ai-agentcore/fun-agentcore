package com.funagent.controller.developer;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.aliyun.agentcore20260804.models.*;
import com.aliyun.tea.TeaException;
import com.aliyun.tea.TeaModel;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.funagent.core.advice.ExceptionAdvice;
import com.funagent.core.advice.ResponseWrapAdvice;
import com.funagent.core.annotation.DeveloperAuth;
import com.funagent.core.exception.BusinessException;
import com.funagent.core.exception.ErrorCode;
import com.funagent.service.AgentCoreAccessControlService;
import com.funagent.service.AgentCoreApiService;
import com.funagent.service.MemoryMcpProvisioningService;
import com.funagent.support.enums.AgentCoreResourceType;
import java.lang.reflect.Method;
import java.util.*;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.accept.ContentNegotiationManagerFactoryBean;

class DeveloperAgentCoreMemoryControllerTest {
    private static final String ROOT = "/developer/workspaces/ws/memorystores/store";
    private static final ObjectMapper JSON = new ObjectMapper().setSerializationInclusion(JsonInclude.Include.NON_NULL);
    private final AgentCoreApiService api = mock(AgentCoreApiService.class);
    private final AgentCoreAccessControlService access = mock(AgentCoreAccessControlService.class);
    private MockMvc mvc;

    record Route(String operation, String method, String path, String body, Map<String, String> query) {}

    @BeforeEach void setup() throws Exception {
        var negotiation = new ContentNegotiationManagerFactoryBean();
        negotiation.setDefaultContentType(MediaType.APPLICATION_JSON);
        negotiation.afterPropertiesSet();
        mvc = MockMvcBuilders.standaloneSetup(new DeveloperAgentCoreMemoryController(
                        api, access, mock(MemoryMcpProvisioningService.class)))
                .setControllerAdvice(new ResponseWrapAdvice(), new ExceptionAdvice())
                .setContentNegotiationManager(negotiation.getObject()).build();
        for (Route route : routes().toList()) {
            Method method = Arrays.stream(AgentCoreApiService.class.getMethods())
                    .filter(candidate -> candidate.getName().equals(route.operation())).findFirst().orElseThrow();
            Object response = reply(method.getReturnType(), responseBody(route.operation()));
            Object stub = doReturn(response).when(api);
            Object[] arguments = Arrays.stream(method.getParameterTypes())
                    .map(type -> type == String.class ? anyString() : any(type)).toArray();
            method.invoke(stub, arguments);
        }
    }

    @ParameterizedTest @MethodSource("routes")
    void newEndpointsBindOwnedDtosAndCheckStoreBeforeSdk(Route route) throws Exception {
        var response = mvc.perform(request(route)).andExpect(status().isOk());
        var calls = mockingDetails(api).getInvocations();
        assertThat(calls).hasSize(1);
        var call = calls.iterator().next();
        assertThat(call.getMethod().getName()).isEqualTo(route.operation());
        assertThat(call.getArgument(0, String.class)).isEqualTo("ws");
        assertThat(call.getArgument(1, String.class)).isEqualTo("store");
        var ordered = inOrder(access, api);
        ordered.verify(access).assertCurrentUserResourceAccess("ws", AgentCoreResourceType.MEMORY_STORE, "store");
        call.getMethod().invoke(ordered.verify(api), call.getArguments());
        ordered.verifyNoMoreInteractions();
        for (Object argument : call.getArguments()) {
            if (argument instanceof TeaModel sdk) {
                if (route.body() != null) {
                    TeaModel body = (TeaModel) sdk.getClass().getMethod("getBody").invoke(sdk);
                    assertThat(JSON.<JsonNode>valueToTree(body.toMap())).isEqualTo(JSON.readTree(route.body()));
                } else {
                    Map<String, String> actual = new LinkedHashMap<>();
                    sdk.toMap().forEach((key, value) -> actual.put(key, String.valueOf(value)));
                    assertThat(actual).isEqualTo(route.query());
                }
            }
        }
        if (route.operation().startsWith("list")) {
            response.andExpect(jsonPath("$.data.items").isArray())
                    .andExpect(jsonPath("$.data.nextToken").value("cursor"))
                    .andExpect(jsonPath("$.data.data").doesNotExist());
            if (route.operation().equals("listMemorySessionMessages")) {
                response.andExpect(jsonPath("$.data.totalCount").doesNotExist())
                        .andExpect(jsonPath("$.data.items[0].role").value("user"))
                        .andExpect(jsonPath("$.data.items[0].content").value("原始消息"));
            } else response.andExpect(jsonPath("$.data.totalCount").value(9));
        }
        assertThat(DeveloperAgentCoreMemoryController.class.isAnnotationPresent(DeveloperAuth.class)).isTrue();
    }

    @ParameterizedTest @MethodSource("routes")
    void newEndpointsRejectAccessBeforeCallingSdk(Route route) throws Exception {
        doThrow(new BusinessException(ErrorCode.FORBIDDEN, "memory denied"))
                .when(access).assertCurrentUserResourceAccess("ws", AgentCoreResourceType.MEMORY_STORE, "store");
        mvc.perform(request(route)).andExpect(status().isForbidden());
        verifyNoInteractions(api);
    }

    @Test void directWritesKeepPerItemTypesMetadataAndTeamScope() throws Exception {
        when(api.addMemories(eq("ws"), eq("store"), any())).thenReturn((AddMemoriesResponse) reply(
                AddMemoriesResponse.class, Map.of("data", Map.of("memories", List.of(Map.of("memoryId", "memory-1"))))));
        mvc.perform(post(ROOT + "/memories").contentType(MediaType.APPLICATION_JSON).content("""
                {"extract":false,"scope":{"teamId":"team-1"},
                 "memories":[{"text":"直接写入","type":"semantic","metadata":{"source":"manual"}}]}
                """))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.memories[0].memoryId").value("memory-1"));
        var request = ArgumentCaptor.forClass(AddMemoriesRequest.class);
        verify(api).addMemories(eq("ws"), eq("store"), request.capture());
        var body = request.getValue().getBody();
        assertThat(body.getExtract()).isFalse();
        assertThat(body.getScope().getTeamId()).isEqualTo("team-1");
        assertThat(body.getMemories().get(0).getMetadata()).containsEntry("source", "manual");
        assertThat(body.getMemories().get(0).getType()).isEqualTo("semantic");
        assertThat(body.getText()).isNull();
    }

    @Test void extractionKeepsMessageTimeAndReturnsAllTaskIds() throws Exception {
        when(api.addMemories(eq("ws"), eq("store"), any())).thenReturn((AddMemoriesResponse) reply(
                AddMemoriesResponse.class, Map.of("data", Map.of("taskId", "one", "taskIds", List.of("one", "two")))));
        mvc.perform(post(ROOT + "/memories").contentType(MediaType.APPLICATION_JSON).content("""
                {"extract":true,"sync":false,"messages":[
                 {"role":"user","content":"昨天去了杭州","referenceTime":"2026-11-30T12:00:00+08:00"}]}
                """))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.taskIds[1]").value("two"));
        var request = ArgumentCaptor.forClass(AddMemoriesRequest.class);
        verify(api).addMemories(eq("ws"), eq("store"), request.capture());
        assertThat(request.getValue().getBody().getMessages().get(0).getReferenceTime())
                .isEqualTo("2026-11-30T12:00:00+08:00");
    }

    @Test void listKeepsFalseAndJsonArrayStringFilters() throws Exception {
        when(api.listMemories(eq("ws"), eq("store"), any())).thenReturn((ListMemoriesResponse) reply(
                ListMemoriesResponse.class, Map.of("items", List.of(), "maxResults", 2)));
        mvc.perform(get(ROOT + "/memories").param("teamId", "team-1").param("types", "[\"semantic\"]")
                        .param("source", "direct").param("valid", "false").param("updatedAtFrom", "2026-11-01T00:00:00Z")
                        .param("updatedAtTo", "2026-11-30T00:00:00Z"))
                .andExpect(status().isOk());
        var request = ArgumentCaptor.forClass(ListMemoriesRequest.class);
        verify(api).listMemories(eq("ws"), eq("store"), request.capture());
        assertThat(request.getValue().getTypes()).isEqualTo("[\"semantic\"]");
        assertThat(request.getValue().getValid()).isFalse();
        assertThat(request.getValue().getTeamId()).isEqualTo("team-1");
        assertThat(request.getValue().getUpdatedAtFrom()).isEqualTo("2026-11-01T00:00:00Z");
        assertThat(request.getValue().getUpdatedAtTo()).isEqualTo("2026-11-30T00:00:00Z");
    }

    @Test void deleteReturnsThePlatformStatus() throws Exception {
        for (String state : List.of("Deleting", "DeleteFailed")) {
            when(api.deleteMemoryStore("ws", "store")).thenReturn((DeleteMemoryStoreResponse) reply(
                    DeleteMemoryStoreResponse.class, Map.of("data", Map.of(
                            "memoryStoreId", "ms-1", "memoryStoreName", "store", "status", state))));
            mvc.perform(delete(ROOT)).andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.status").value(state))
                    .andExpect(jsonPath("$.data.memoryStoreName").value("store"));
        }
    }

    @Test void lowerErrorIsPreservedAndThrownDeleteDoesNotRemoveLocalOwnership() throws Exception {
        TeaException failure = new TeaException(Map.of("code", "Memory.Original.Error", "message", "original detail",
                "data", Map.of("statusCode", 409, "RequestId", "original-request")));
        when(api.deleteMemoryStore("ws", "store")).thenThrow(failure);
        mvc.perform(delete(ROOT)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("Memory.Original.Error"))
                .andExpect(jsonPath("$.message").value("original detail"))
                .andExpect(jsonPath("$.requestId").value("original-request"));
        verify(access, never()).removeResource(any(), any(), any());
        when(api.retryMemoryTask("ws", "store", "task-1")).thenThrow(failure);
        mvc.perform(post(ROOT + "/memory-tasks/task-1/actions/retry")).andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("original detail"));
    }

    private MockHttpServletRequestBuilder request(Route route) {
        var request = org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                .request(HttpMethod.valueOf(route.method()), ROOT + route.path());
        route.query().forEach(request::param);
        if (route.body() != null) request.contentType(MediaType.APPLICATION_JSON).content(route.body());
        return request;
    }

    private static Object reply(Class<?> type, Map<String, Object> body) throws Exception {
        return type.getMethod("build", Map.class).invoke(null, Map.of("body", body));
    }

    private static Map<String, Object> responseBody(String operation) {
        Map<String, Object> rule = Map.of("ruleId", "rule-1", "name", "rule", "enabled", false,
                "strategy", Map.of("type", "semantic", "instruction", ""));
        Object item = switch (operation) {
            case "listMemorySessionMessages" -> Map.of("role", "user", "content", "原始消息");
            case "listMemorySessions" -> Map.of("sessionId", "session-1", "teamId", "team-1", "title", "来源会话");
            case "listMemoryTasks" -> Map.of("taskId", "task-1", "status", "RUNNING", "inputTokenCount", 12L);
            default -> rule;
        };
        return Map.of("items", List.of(item), "maxResults", 2, "nextToken", "cursor", "totalCount", 9L,
                "data", operation.equals("retryMemoryTask") ? Map.of("taskId", "task-1", "status", "RUNNING") : rule);
    }

    static Stream<Route> routes() {
        return Stream.of(
                new Route("listMemorySessions", "GET", "/sessions", null,
                        Map.of("teamId", "team-1", "userId", "user-1", "agentId", "agent-1", "maxResults", "2", "nextToken", "before")),
                new Route("listMemorySessionMessages", "GET", "/messages", null,
                        Map.of("sessionId", "session-1", "userId", "user-1", "agentId", "agent-1", "maxResults", "2", "nextToken", "before")),
                new Route("deleteMemorySession", "DELETE", "/memory-sessions/session-1", null,
                        Map.of("teamId", "team-1", "userId", "user-1", "agentId", "agent-1")),
                new Route("createMemoryRule", "POST", "/memory-rules",
                        "{\"name\":\"rule\",\"enabled\":false,\"strategy\":{\"type\":\"semantic\",\"instruction\":\"偏好\"}}", Map.of()),
                new Route("listMemoryRules", "GET", "/memory-rules", null,
                        Map.of("nameLike", "规则 +", "enabled", "false", "maxResults", "2", "nextToken", "before")),
                new Route("getMemoryRule", "GET", "/memory-rules/rule-1", null, Map.of()),
                new Route("updateMemoryRule", "PUT", "/memory-rules/rule-1",
                        "{\"enabled\":false,\"strategy\":{\"instruction\":\"\"}}", Map.of()),
                new Route("deleteMemoryRule", "DELETE", "/memory-rules/rule-1", null, Map.of()),
                new Route("listMemoryTasks", "GET", "/memory-tasks", null,
                        Map.of("ruleId", "rule-1", "status", "FAILED", "maxResults", "2", "nextToken", "before")),
                new Route("retryMemoryTask", "POST", "/memory-tasks/task-1/actions/retry", null, Map.of()),
                new Route("revokeMemory", "POST", "/memories/memory-1/actions/revoke", null, Map.of()));
    }
}
