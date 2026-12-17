package com.funagent.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.aliyun.agentcore20260804.models.GetManagedAgentResponse;
import com.aliyun.agentcore20260804.models.GetManagedAgentResponseBody;
import com.aliyun.agentcore20260804.models.GetManagedAgentResponseBody.GetManagedAgentResponseBodyData;
import com.aliyun.agentcore20260804.models.GetServiceEndpointApiKeyResponse;
import com.aliyun.agentcore20260804.models.GetServiceEndpointApiKeyResponseBody;
import com.aliyun.agentcore20260804.models.GetServiceEndpointApiKeyResponseBody.GetServiceEndpointApiKeyResponseBodyData;
import com.aliyun.agentcore20260804.models.ListServiceEndpointsResponse;
import com.aliyun.agentcore20260804.models.ListServiceEndpointsResponseBody;
import com.aliyun.agentcore20260804.models.ListServiceEndpointsResponseBody.ListServiceEndpointsResponseBodyItems;
import com.aliyun.agentcore20260804.models.ListServiceEndpointsResponseBody.ListServiceEndpointsResponseBodyItemsAccessUrls;
import com.aliyun.agentcore20260804.models.ListServiceEndpointsResponseBody.ListServiceEndpointsResponseBodyItemsAuthentication;
import com.aliyun.agentcore20260804.models.ListServiceEndpointsResponseBody.ListServiceEndpointsResponseBodyItemsTarget;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import com.funagent.core.security.ContextHolder;
import com.funagent.dto.params.agentcore.chat.AgentChatParam;
import com.funagent.dto.result.agentcore.agent.AgentSummaryResult;
import com.funagent.entity.UserLlmSession;
import com.funagent.repository.UserLlmSessionRepository;
import com.funagent.service.AgentCoreAccessControlService;
import com.funagent.service.AgentCoreAgentAggregationService;
import com.funagent.service.AgentCoreApiService;
import com.funagent.service.AgentCoreConversationService.PreparedChat;
import com.funagent.support.enums.AgentCoreResourceType;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;

class AgentCoreConversationServiceImplTest {

    private static final String NORMAL_STREAM =
            "data: {\"type\":\"TEXT_MESSAGE_CONTENT\",\"delta\":\"你好\"}\n\n"
                    + "data: {\"type\":\"RUN_FINISHED\"}\n\n";

    private ContextHolder contextHolder;
    private UserLlmSessionRepository sessionRepository;
    private AgentCoreAccessControlService accessControlService;
    private AgentCoreAgentAggregationService agentAggregationService;
    private AgentCoreApiService agentCoreApiService;
    private AgentCoreConversationServiceImpl service;
    private final List<HttpServer> upstreams = new ArrayList<>();

    @BeforeEach
    void setUp() {
        contextHolder = mock(ContextHolder.class);
        sessionRepository = mock(UserLlmSessionRepository.class);
        accessControlService = mock(AgentCoreAccessControlService.class);
        agentAggregationService = mock(AgentCoreAgentAggregationService.class);
        agentCoreApiService = mock(AgentCoreApiService.class);
        service = new AgentCoreConversationServiceImpl(
                contextHolder,
                new ObjectMapper(),
                sessionRepository,
                accessControlService,
                agentAggregationService,
                agentCoreApiService);
        when(contextHolder.getUser()).thenReturn("user-1");
    }

    @AfterEach
    void stopLocalUpstreams() {
        upstreams.forEach(upstream -> upstream.stop(0));
    }

    @Test
    void streamChat_reportsErrorWhenUpstreamClosesBeforeResponseHeaders() throws Exception {
        URI uri = startUpstream(exchange -> exchange.close());

        String output = streamOutput(uri);

        assertThat(output).contains("event: RUN_ERROR", "Agent 连接失败或响应中断");
        verifyNoInteractions(sessionRepository);
    }

    @Test
    void streamChat_reportsConnectionRefusalInsteadOfReturningAnEmptySuccess() throws Exception {
        int closedPort;
        try (ServerSocket socket = new ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"))) {
            closedPort = socket.getLocalPort();
        }

        String output = streamOutput(URI.create("http://127.0.0.1:" + closedPort + "/ag-ui/agent"));

        assertThat(output).contains("event: RUN_ERROR", "Agent 连接失败或响应中断");
        verifyNoInteractions(sessionRepository);
    }

    @Test
    void streamChat_reportsErrorWhenUpstreamBodyIsTruncated() throws Exception {
        URI uri = startUpstream(exchange -> {
            byte[] partial = "data: {\"type\":\"TEXT_MESSAGE_CONTENT\",\"delta\":\"partial\"}\n\n"
                    .getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "text/event-stream");
            exchange.sendResponseHeaders(200, partial.length + 100);
            exchange.getResponseBody().write(partial);
            // Intentionally close a fixed-length body before sending all declared bytes.
            exchange.close();
        });

        String output = streamOutput(uri);

        assertThat(output).contains("event: RUN_ERROR", "Agent 连接失败或响应中断");
        verifyNoInteractions(sessionRepository);
    }

    @Test
    void streamChat_separatesErrorEventFromAnUpstreamFrameTruncatedMidLine() throws Exception {
        String partial = "data: {\"type\":\"TEXT_MESSAGE_CONTENT\",\"delta\":\"par";
        CountDownLatch partialForwarded = new CountDownLatch(1);
        URI uri = startUpstream(exchange -> {
            byte[] bytes = partial.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "text/event-stream");
            exchange.sendResponseHeaders(200, bytes.length + 100);
            try {
                exchange.getResponseBody().write(bytes);
                exchange.getResponseBody().flush();
                // Ensure the client has received the half-frame before truncating the body.
                if (!partialForwarded.await(5, TimeUnit.SECONDS)) {
                    throw new IOException("partial SSE frame was not forwarded");
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IOException(e);
            } finally {
                exchange.close();
            }
        });
        ByteArrayOutputStream output = new ByteArrayOutputStream() {
            @Override
            public synchronized void write(byte[] bytes, int offset, int length) {
                super.write(bytes, offset, length);
                if (toString(StandardCharsets.UTF_8).contains(partial)) partialForwarded.countDown();
            }
        };

        service.streamChat(preparedChat(uri), output);

        assertThat(output.toString(StandardCharsets.UTF_8))
                .startsWith(partial + "\n\nevent: RUN_ERROR\ndata: ")
                .contains("Agent 连接失败或响应中断");
        verifyNoInteractions(sessionRepository);
    }

    @Test
    void streamChat_keepsHttpFailureAsAnErrorEvent() throws Exception {
        URI uri = startUpstream(exchange -> {
            exchange.sendResponseHeaders(503, -1);
            exchange.close();
        });

        assertThat(streamOutput(uri)).contains("event: RUN_ERROR", "HTTP 503");
        verifyNoInteractions(sessionRepository);
    }

    @Test
    void streamChat_forwardsNormalEventsAndRetainsAssistantHistoryPersistence() throws Exception {
        URI uri = normalUpstream();
        UserLlmSession session = UserLlmSession.builder()
                .userId("user-1").workspaceId("ws-1").agentId("agent-1").sessionId("session-1")
                .messages("[{\"role\":\"user\",\"content\":\"hello\"}]")
                .build();
        when(sessionRepository.findByUserIdAndWorkspaceIdAndAgentIdAndSessionId(
                        "user-1", "ws-1", "agent-1", "session-1"))
                .thenReturn(Optional.of(session));

        assertThat(streamOutput(uri)).isEqualTo(NORMAL_STREAM);
        verify(sessionRepository).save(session);
        assertThat(session.getMessages()).contains("hello", "assistant", "你好");
        assertThat(session.getEndTime()).isNotNull();
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void streamChat_doesNotTryToSendAnUpstreamErrorAfterClientWriteOrFlushFailure(boolean failOnFlush)
            throws Exception {
        URI uri = normalUpstream();
        ByteArrayOutputStream accepted = new ByteArrayOutputStream();
        int[] writeAttempts = {0};
        int[] flushAttempts = {0};
        OutputStream disconnectedClient = new OutputStream() {
            @Override
            public void write(int value) throws IOException {
                writeAttempts[0]++;
                if (!failOnFlush) throw new IOException("client stream unavailable");
                accepted.write(value);
            }

            @Override
            public void write(byte[] bytes, int offset, int length) throws IOException {
                writeAttempts[0]++;
                if (!failOnFlush) throw new IOException("client stream unavailable");
                accepted.write(bytes, offset, length);
            }

            @Override
            public void flush() throws IOException {
                flushAttempts[0]++;
                throw new IOException("client flush unavailable");
            }
        };

        service.streamChat(preparedChat(uri), disconnectedClient);

        assertThat(writeAttempts[0]).isEqualTo(1);
        assertThat(flushAttempts[0]).isEqualTo(failOnFlush ? 1 : 0);
        assertThat(accepted.toString(StandardCharsets.UTF_8)).doesNotContain("RUN_ERROR");
        verifyNoInteractions(sessionRepository);
    }

    private URI startUpstream(HttpHandler handler) throws IOException {
        HttpServer upstream = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        upstream.createContext("/ag-ui/agent", handler);
        upstream.start();
        upstreams.add(upstream);
        return URI.create("http://127.0.0.1:" + upstream.getAddress().getPort() + "/ag-ui/agent");
    }

    private URI normalUpstream() throws IOException {
        return startUpstream(exchange -> {
            byte[] response = NORMAL_STREAM.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "text/event-stream");
            exchange.sendResponseHeaders(200, response.length);
            try (OutputStream output = exchange.getResponseBody()) {
                output.write(response);
            } finally {
                exchange.close();
            }
        });
    }

    private String streamOutput(URI uri) {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        service.streamChat(preparedChat(uri), output);
        return output.toString(StandardCharsets.UTF_8);
    }

    private PreparedChat preparedChat(URI uri) {
        return new PreparedChat("user-1", "ws-1", "agent-1", "demo-agent", "session-1", "run-1",
                uri, Map.of("Content-Type", "application/json"), "{}");
    }

    @ParameterizedTest
    @ValueSource(strings = {"omitted", "blank", "overrides"})
    void prepareChat_resolvesEndpointAndForwardsPromptVariables(String mode) throws Exception {
        when(agentAggregationService.listAll("ws-1", null))
                .thenReturn(List.of(AgentSummaryResult.builder()
                        .agentId("agent-1")
                        .type("ManagedAgent")
                        .name("demo-agent")
                        .build()));
        when(agentCoreApiService.getManagedAgent("ws-1", "agent-1"))
                .thenReturn(new GetManagedAgentResponse().setBody(
                        new GetManagedAgentResponseBody().setData(
                                new GetManagedAgentResponseBodyData()
                                        .setAgentId("agent-1")
                                        .setName("demo-agent"))));
        when(agentCoreApiService.listServiceEndpoints(eq("ws-1"), any()))
                .thenReturn(serviceEndpoints());
        when(agentCoreApiService.getServiceEndpointApiKey(eq("ws-1"), eq("se-1"), any()))
                .thenReturn(new GetServiceEndpointApiKeyResponse().setBody(
                        new GetServiceEndpointApiKeyResponseBody().setData(
                                new GetServiceEndpointApiKeyResponseBodyData()
                                        .setServiceEndpointId("se-1")
                                        .setApiKeyName("x-api-key")
                                        .setApiKey("backend-secret"))));
        when(sessionRepository.findByUserIdAndWorkspaceIdAndAgentIdAndSessionId(
                        "user-1", "ws-1", "agent-1", "session-1"))
                .thenReturn(Optional.empty());
        when(sessionRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        AgentChatParam param = new AgentChatParam();
        param.setAgentId("agent-1");
        param.setRunId("run-1");
        AgentChatParam.Message message = new AgentChatParam.Message();
        message.setRole("user");
        message.setContent("hello");
        param.setMessages(List.of(message));
        if ("blank".equals(mode)) param.setPromptVariables(Map.of("topic", " "));
        if ("overrides".equals(mode)) {
            Map<String, String> values = new java.util.LinkedHashMap<>();
            values.put("topic", " 产品设计 ");
            values.put("empty", " ");
            values.put("unset", null);
            param.setPromptVariables(values);
        }

        PreparedChat prepared = service.prepareChat("ws-1", "session-1", param);

        assertThat(prepared.getInvocationUri().toString())
                .isEqualTo("https://agent.example.com/agents/agent-1/default/ag-ui/agent");
        assertThat(prepared.getHeaders())
                .containsEntry("x-api-key", "backend-secret")
                .containsEntry("X-AgentCore-Session-ID", "session-1");
        assertThat(prepared.getRequestBody())
                .contains("\"threadId\":\"session-1\"")
                .contains("\"runId\":\"run-1\"")
                .doesNotContain("backend-secret");

        var forwarded = new ObjectMapper().readTree(prepared.getRequestBody()).path("forwardedProps");
        if ("overrides".equals(mode)) {
            assertThat(forwarded.path("system_prompt_vars").path("topic").asText()).isEqualTo("产品设计");
            assertThat(forwarded.path("system_prompt_vars").size()).isEqualTo(1);
        } else {
            assertThat(forwarded.size()).isZero();
        }

        ArgumentCaptor<UserLlmSession> sessionCaptor =
                ArgumentCaptor.forClass(UserLlmSession.class);
        verify(sessionRepository).save(sessionCaptor.capture());
        assertThat(sessionCaptor.getValue().getUserId()).isEqualTo("user-1");
        assertThat(sessionCaptor.getValue().getWorkspaceId()).isEqualTo("ws-1");
        assertThat(sessionCaptor.getValue().getAgentId()).isEqualTo("agent-1");
        assertThat(sessionCaptor.getValue().getMessages()).contains("hello");
        verify(accessControlService).assertCurrentUserResourceAccess(
                "ws-1", AgentCoreResourceType.MANAGED_AGENT, "agent-1");
    }

    private static ListServiceEndpointsResponse serviceEndpoints() {
        ListServiceEndpointsResponseBodyItems item =
                new ListServiceEndpointsResponseBodyItems()
                        .setServiceEndpointId("se-1")
                        .setEndpointType("DEFAULT")
                        .setStatus("READY")
                        .setTarget(new ListServiceEndpointsResponseBodyItemsTarget()
                                .setAgentId("agent-1")
                                .setAgentVersion("latest"))
                        .setAuthentication(
                                new ListServiceEndpointsResponseBodyItemsAuthentication()
                                        .setType("API_KEY"))
                        .setAccessUrls(List.of(
                                new ListServiceEndpointsResponseBodyItemsAccessUrls()
                                        .setAccessType("INTERNET")
                                        .setStatus("READY")
                                        .setUrl("https://agent.example.com/agents/agent-1/default")));
        return new ListServiceEndpointsResponse().setBody(
                new ListServiceEndpointsResponseBody()
                        .setItems(List.of(item))
                        .setMaxResults(100));
    }
}
