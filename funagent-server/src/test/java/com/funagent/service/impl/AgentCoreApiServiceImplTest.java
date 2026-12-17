package com.funagent.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.aliyun.agentcore20260804.Client;
import com.aliyun.agentcore20260804.models.ListWorkspacesRequest;
import com.aliyun.agentcore20260804.models.ListWorkspacesResponse;
import com.aliyun.tea.TeaException;
import com.aliyun.teaopenapi.models.Config;
import com.funagent.client.AgentCoreClientFactory;
import com.funagent.core.exception.BusinessException;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class AgentCoreApiServiceImplTest {

    @Test
    void deleteMcp_sendsWorkspaceAndServerIdInTheirActualSdkPathPositions() throws Exception {
        AtomicReference<String> method = new AtomicReference<>();
        AtomicReference<String> path = new AtomicReference<>();
        HttpServer upstream = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        upstream.createContext("/", exchange -> {
            method.set(exchange.getRequestMethod());
            path.set(exchange.getRequestURI().getPath());
            byte[] response = "{\"requestId\":\"local-test\"}".getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, response.length);
            try (var output = exchange.getResponseBody()) {
                output.write(response);
            } finally {
                exchange.close();
            }
        });
        upstream.start();
        try {
            // Real SDK, dummy credentials, local HTTP transport: verify the wire contract,
            // rather than mocking two interchangeable String arguments.
            Client client = new Client(new Config()
                    .setAccessKeyId("local-test-key")
                    .setAccessKeySecret("local-test-secret")
                    .setEndpoint("127.0.0.1:" + upstream.getAddress().getPort())
                    .setProtocol("http")
                    .setConnectTimeout(2000)
                    .setReadTimeout(2000));
            AgentCoreClientFactory clientFactory = mock(AgentCoreClientFactory.class);
            when(clientFactory.requireClient()).thenReturn(client);

            new AgentCoreApiServiceImpl(clientFactory).deleteMcp("ws-workspace", "mcp-server");

            assertThat(method.get()).isEqualTo("DELETE");
            assertThat(path.get()).isEqualTo("/workspaces/ws-workspace/mcp-servers/mcp-server");
        } finally {
            upstream.stop(0);
        }
    }

    @Test
    void listWorkspaces_delegatesThroughTypedApiBoundary() throws Exception {
        AgentCoreClientFactory clientFactory = mock(AgentCoreClientFactory.class);
        Client client = mock(Client.class);
        ListWorkspacesRequest request = new ListWorkspacesRequest();
        ListWorkspacesResponse expected = new ListWorkspacesResponse();
        when(clientFactory.requireClient()).thenReturn(client);
        when(client.listWorkspaces(same(request))).thenReturn(expected);

        AgentCoreApiServiceImpl service = new AgentCoreApiServiceImpl(clientFactory);

        assertThat(service.listWorkspaces(request)).isSameAs(expected);
    }

    @Test
    void upstreamConflict_preservesConflictStatus() throws Exception {
        AgentCoreClientFactory clientFactory = mock(AgentCoreClientFactory.class);
        Client client = mock(Client.class);
        ListWorkspacesRequest request = new ListWorkspacesRequest();
        TeaException conflict = new TeaException(Map.of(
                "code", "Conflict",
                "message", "upstream resource state conflict"));
        conflict.setStatusCode(HttpStatus.CONFLICT.value());
        when(clientFactory.requireClient()).thenReturn(client);
        when(client.listWorkspaces(same(request))).thenThrow(conflict);

        AgentCoreApiServiceImpl service = new AgentCoreApiServiceImpl(clientFactory);

        assertThatThrownBy(() -> service.listWorkspaces(request))
                .isInstanceOfSatisfying(BusinessException.class, e -> {
                    assertThat(e.getStatus()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(e.getCode()).isEqualTo("CONFLICT");
                    assertThat(e.getCause()).isSameAs(conflict);
                });
    }
}
