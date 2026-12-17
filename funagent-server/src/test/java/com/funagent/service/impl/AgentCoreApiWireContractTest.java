package com.funagent.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.aliyun.agentcore20260804.Client;
import com.aliyun.tea.TeaModel;
import com.aliyun.teaopenapi.models.Config;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.funagent.client.AgentCoreClientFactory;
import com.funagent.mapper.agentcore.AgentCoreDtoMapper;
import com.funagent.service.AgentCoreApiService;
import com.sun.net.httpserver.HttpServer;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;

/** Real generated SDK over loopback HTTP. No cloud credentials or cloud mutations. */
class AgentCoreApiWireContractTest {

    private static final ObjectMapper JSON = new ObjectMapper();
    private static final TypeReference<Map<String, Object>> MAP = new TypeReference<>() {};
    private static final AtomicReference<CapturedRequest> CAPTURED = new AtomicReference<>();
    private static final String WS = "ws-workspace";
    private static final String ROOT = "/workspaces/" + WS;
    private static HttpServer upstream;
    private static AgentCoreApiService service;

    record CapturedRequest(String method, String path, Map<String, String> query,
            String contentType, String body) {}

    record Contract(String operation, String method, String path, List<String> ids) {
        @Override public String toString() { return operation; }
    }

    @BeforeAll
    static void startLocalUpstream() throws Exception {
        upstream = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        upstream.createContext("/", exchange -> {
            CAPTURED.set(new CapturedRequest(exchange.getRequestMethod(),
                    exchange.getRequestURI().getPath(), decodeForm(exchange.getRequestURI().getRawQuery()),
                    exchange.getRequestHeaders().getFirst("Content-Type"),
                    new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8)));
            byte[] response = "{}".getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, response.length);
            try (var output = exchange.getResponseBody()) { output.write(response); }
            finally { exchange.close(); }
        });
        upstream.start();
        Client client = new Client(new Config().setAccessKeyId("local-test-key")
                .setAccessKeySecret("local-test-secret").setProtocol("http")
                .setEndpoint("127.0.0.1:" + upstream.getAddress().getPort())
                .setConnectTimeout(2000).setReadTimeout(2000));
        AgentCoreClientFactory factory = mock(AgentCoreClientFactory.class);
        when(factory.requireClient()).thenReturn(client);
        service = new AgentCoreApiServiceImpl(factory);
    }

    @AfterAll
    static void stopLocalUpstream() { if (upstream != null) upstream.stop(0); }

    @Test
    void matrixCoversEverySdkAdapterOperation() {
        assertThat(contracts().map(Contract::operation))
                .containsExactlyInAnyOrderElementsOf(Arrays.stream(AgentCoreApiService.class.getMethods())
                        .map(Method::getName).toList());
    }

    @Test
    void partialMemoryRuleUpdateKeepsFalseAndEmptyInstructionWithoutSendingOmittedFields() throws Exception {
        String input = "{\"enabled\":false,\"strategy\":{\"instruction\":\"\"}}";
        var dto = JSON.readValue(input, com.funagent.dto.params.agentcore.memory.UpdateMemoryRuleParam.class);
        service.updateMemoryRule(WS, "memory-store", "rule-resource", AgentCoreDtoMapper.toSdk(dto));
        CapturedRequest request = CAPTURED.get();
        String body = request.contentType().contains("application/x-www-form-urlencoded")
                ? decodeForm(request.body()).get("body") : request.body();
        assertThat(JSON.readTree(body)).isEqualTo(JSON.readTree(input));
    }

    @TestFactory
    Stream<DynamicTest> sdkEmitsExpectedPathQueryAndFunAgentDtoBody() {
        return contracts().map(contract -> DynamicTest.dynamicTest(contract.operation(), () -> verify(contract)));
    }

    private void verify(Contract contract) throws Exception {
        Method api = Arrays.stream(AgentCoreApiService.class.getMethods())
                .filter(method -> method.getName().equals(contract.operation())).findFirst().orElseThrow();
        Object[] arguments = new Object[api.getParameterCount()];
        int idIndex = 0;
        Map<String, String> expectedQuery = new LinkedHashMap<>();
        JsonNode expectedBody = null;
        for (int i = 0; i < arguments.length; i++) {
            Class<?> type = api.getParameterTypes()[i];
            if (type == String.class) {
                arguments[i] = contract.ids().get(idIndex++);
                continue;
            }
            assertThat(TeaModel.class.isAssignableFrom(type)).isTrue();
            Method mapper = Arrays.stream(AgentCoreDtoMapper.class.getMethods())
                    .filter(method -> method.getName().equals("toSdk") && method.getReturnType() == type)
                    .filter(method -> !method.getParameterTypes()[0].getSimpleName()
                            .equals("ListKnowledgeBaseConnectionsParam"))
                    .findFirst().orElseThrow();
            Object source = sample(mapper.getParameterTypes()[0]);
            Object[] mapperArguments = new Object[mapper.getParameterCount()];
            mapperArguments[0] = source;
            for (int j = 1; j < mapperArguments.length; j++) {
                boolean version = contract.operation().equals("installMcpMarketItem") && j == 1;
                String value = version ? "1.0.1" : "token +/& 测试";
                mapperArguments[j] = value;
                expectedQuery.put(version ? "templateVersion" : "clientToken", value);
            }
            arguments[i] = mapper.invoke(null, mapperArguments);
            if (Arrays.stream(type.getMethods()).anyMatch(method -> method.getName().equals("getBody"))) {
                expectedBody = JSON.readTree(JSON.writeValueAsBytes(source));
            } else {
                JSON.convertValue(source, MAP).forEach((key, value) -> expectedQuery.put(key, String.valueOf(value)));
            }
        }
        CAPTURED.set(null);
        assertThat(api.invoke(service, arguments)).isNotNull();
        CapturedRequest request = CAPTURED.get();
        assertThat(request).isNotNull();
        assertThat(request.method()).isEqualTo(contract.method());
        assertThat(request.path()).isEqualTo(contract.path());
        assertThat(request.query()).containsExactlyInAnyOrderEntriesOf(expectedQuery);
        if (expectedBody != null) {
            // ROA SDK represents CloudSpec JSON body parameters as a formData "body" value.
            String body = request.contentType().contains("application/x-www-form-urlencoded")
                    ? decodeForm(request.body()).get("body") : request.body();
            assertThat(body).isNotBlank();
            assertThat(JSON.readTree(body)).isEqualTo(expectedBody);
        } else {
            assertThat(request.body()).isEmpty();
        }
    }

    private static Map<String, String> decodeForm(String raw) {
        Map<String, String> result = new LinkedHashMap<>();
        if (raw == null || raw.isEmpty()) return result;
        for (String entry : raw.split("&")) {
            String[] pair = entry.split("=", 2);
            result.put(URLDecoder.decode(pair[0], StandardCharsets.UTF_8),
                    URLDecoder.decode(pair.length == 2 ? pair[1] : "", StandardCharsets.UTF_8));
        }
        return result;
    }

    /** Populate nested public DTO fields so silent drops are observable at the transport boundary. */
    private static Object sample(Type type) throws Exception {
        if (type instanceof ParameterizedType parameterized) {
            Type[] args = parameterized.getActualTypeArguments();
            if (parameterized.getRawType() == List.class) return List.of(sample(args[0]));
            if (parameterized.getRawType() == Map.class) return Map.of("sample-key", sample(args[1]));
        }
        Class<?> cls = (Class<?>) type;
        if (cls == String.class) return "wire +/& 中文";
        if (cls == Integer.class) return 7;
        if (cls == Long.class) return 9L;
        if (cls == Float.class) return 0.25f;
        if (cls == Double.class) return 0.5d;
        if (cls == Boolean.class) return false;
        if (cls == Object.class) return Map.of("value", "wire-value");
        Object value = cls.getConstructor().newInstance();
        for (Field field : cls.getDeclaredFields()) {
            if (Modifier.isStatic(field.getModifiers()) || field.isSynthetic()) continue;
            field.setAccessible(true);
            field.set(value, sample(field.getGenericType()));
        }
        return value;
    }

    private static Contract contract(String operation, String method, String path, String... ids) {
        return new Contract(operation, method, path, List.of(ids));
    }

    private static void crud(List<Contract> cases, String singular, String plural, String resource, String id) {
        String path = ROOT + "/" + resource;
        cases.add(contract("list" + plural, "GET", path, WS));
        cases.add(contract("create" + singular, "POST", path, WS));
        cases.add(contract("get" + singular, "GET", path + "/" + id, WS, id));
        cases.add(contract("update" + singular, "PUT", path + "/" + id, WS, id));
        cases.add(contract("delete" + singular, "DELETE", path + "/" + id, WS, id));
    }

    static Stream<Contract> contracts() {
        List<Contract> cases = new ArrayList<>();
        cases.add(contract("listWorkspaces", "GET", "/workspaces"));
        cases.add(contract("getWorkspace", "GET", ROOT, WS));
        crud(cases, "ManagedAgent", "ManagedAgents", "managed-agents", "agent-managed");
        crud(cases, "CustomAgent", "CustomAgents", "custom-agents", "agent-custom");
        crud(cases, "ExternalAgent", "ExternalAgents", "external-agents", "agent-external");
        crud(cases, "ModelConnection", "ModelConnections", "model-connections", "connection-model");
        crud(cases, "Model", "Models", "models", "model-resource");
        crud(cases, "Credential", "Credentials", "credentials", "credential-resource");
        crud(cases, "Mcp", "Mcps", "mcp-servers", "mcp-resource");
        crud(cases, "MemoryStore", "MemoryStores", "memorystores", "memory-store");
        cases.add(contract("getExternalAgentBootstrapOptions", "GET", ROOT + "/external-agents/agent-external/bootstrap/options", WS, "agent-external"));
        cases.add(contract("createExternalAgentBootstrapToken", "POST", ROOT + "/external-agents/agent-external/bootstrap/create", WS, "agent-external"));
        cases.add(contract("getAgentCodePackageUploadUrl", "POST", ROOT + "/agent-code-packages/upload-url", WS));
        cases.add(contract("validateAgentCodePackageFromOss", "POST", ROOT + "/agent-code-packages/validate-from-oss", WS));
        cases.add(contract("listServiceEndpoints", "GET", ROOT + "/service-endpoints", WS));
        cases.add(contract("getServiceEndpoint", "GET", ROOT + "/service-endpoints/endpoint-resource", WS, "endpoint-resource"));
        cases.add(contract("getServiceEndpointApiKey", "POST", ROOT + "/service-endpoints/endpoint-resource/api-key/get", WS, "endpoint-resource"));
        cases.add(contract("listMcpTools", "GET", ROOT + "/mcp-servers/mcp-resource/tools", WS, "mcp-resource"));
        cases.add(contract("listMcpMarketItems", "GET", ROOT + "/mcp-market/items", WS));
        cases.add(contract("getMcpMarketItem", "GET", ROOT + "/mcp-market/items/market-resource", WS, "market-resource"));
        cases.add(contract("installMcpMarketItem", "POST", ROOT + "/mcp-market/items/market-resource/install", WS, "market-resource"));
        cases.add(contract("listSkills", "GET", ROOT + "/skills", WS));
        cases.add(contract("getSkillDetail", "GET", ROOT + "/skills/skill-resource", WS, "skill-resource"));
        cases.add(contract("getSkillVersionDetail", "GET", ROOT + "/skills/skill-resource/versions/skill-version", WS, "skill-resource", "skill-version"));
        cases.add(contract("createSkillDraft", "POST", ROOT + "/skills", WS));
        cases.add(contract("getSkillImportFileUrl", "GET", ROOT + "/skill-actions/get-import-file-url", WS));
        cases.add(contract("precheckSkillUploadViaOss", "POST", ROOT + "/skill-actions/precheck-upload-via-oss", WS));
        cases.add(contract("uploadSkillViaOss", "POST", ROOT + "/skill-actions/upload-via-oss", WS));
        cases.add(contract("submitSkillVersion", "POST", ROOT + "/skills/skill-resource/versions/skill-version/actions/submit", WS, "skill-resource", "skill-version"));
        cases.add(contract("publishSkillVersion", "POST", ROOT + "/skills/skill-resource/versions/skill-version/actions/publish", WS, "skill-resource", "skill-version"));
        cases.add(contract("redraftSkillVersion", "POST", ROOT + "/skills/skill-resource/versions/skill-version/actions/redraft", WS, "skill-resource", "skill-version"));
        cases.add(contract("deleteSkill", "DELETE", ROOT + "/skills/skill-resource", WS, "skill-resource"));
        cases.add(contract("deleteSkillDraft", "DELETE", ROOT + "/skills/skill-resource/draft", WS, "skill-resource"));
        String memory = ROOT + "/memorystores/memory-store";
        cases.add(contract("addMemories", "POST", memory + "/memories", WS, "memory-store"));
        cases.add(contract("listMemories", "GET", memory + "/memories", WS, "memory-store"));
        cases.add(contract("searchMemories", "POST", memory + "/memories/search", WS, "memory-store"));
        cases.add(contract("getMemory", "GET", memory + "/memories/memory-resource", WS, "memory-store", "memory-resource"));
        cases.add(contract("updateMemory", "PUT", memory + "/memories/memory-resource", WS, "memory-store", "memory-resource"));
        cases.add(contract("deleteMemory", "DELETE", memory + "/memories/memory-resource", WS, "memory-store", "memory-resource"));
        cases.add(contract("getMemoryTask", "GET", memory + "/memory-tasks/task-resource", WS, "memory-store", "task-resource"));
        cases.add(contract("listMemorySessions", "GET", memory + "/sessions", WS, "memory-store"));
        cases.add(contract("listMemorySessionMessages", "GET", memory + "/messages", WS, "memory-store"));
        cases.add(contract("deleteMemorySession", "DELETE", memory + "/memory-sessions/session-resource", WS, "memory-store", "session-resource"));
        cases.add(contract("createMemoryRule", "POST", memory + "/memory-rules", WS, "memory-store"));
        cases.add(contract("listMemoryRules", "GET", memory + "/memory-rules", WS, "memory-store"));
        cases.add(contract("getMemoryRule", "GET", memory + "/memory-rules/rule-resource", WS, "memory-store", "rule-resource"));
        cases.add(contract("updateMemoryRule", "PUT", memory + "/memory-rules/rule-resource", WS, "memory-store", "rule-resource"));
        cases.add(contract("deleteMemoryRule", "DELETE", memory + "/memory-rules/rule-resource", WS, "memory-store", "rule-resource"));
        cases.add(contract("listMemoryTasks", "GET", memory + "/memory-tasks", WS, "memory-store"));
        cases.add(contract("retryMemoryTask", "POST", memory + "/memory-tasks/task-resource/actions/retry", WS, "memory-store", "task-resource"));
        cases.add(contract("revokeMemory", "POST", memory + "/memories/memory-resource/actions/revoke", WS, "memory-store", "memory-resource"));
        return cases.stream();
    }
}
