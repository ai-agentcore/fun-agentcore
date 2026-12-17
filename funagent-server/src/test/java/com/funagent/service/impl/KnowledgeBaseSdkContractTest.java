package com.funagent.service.impl;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.aliyun.agentcore20260804.Client;
import com.aliyun.tea.TeaException;
import com.aliyun.teaopenapi.models.Config;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.funagent.client.AgentCoreClientFactory;
import com.funagent.service.AgentCoreKnowledgeBaseApi;
import com.funagent.dto.params.agentcore.knowledgebase.UpdateKnowledgeBaseParam;
import com.funagent.dto.params.agentcore.knowledgebase.UpdateChunkParam;
import com.sun.net.httpserver.HttpServer;
import java.lang.reflect.Method;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.*;

/** Each generated SDK method is exercised over signed loopback HTTP, with owned DTO round trips. */
class KnowledgeBaseSdkContractTest {
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final AtomicReference<JsonNode> REPLY = new AtomicReference<>();
    private static final AtomicReference<Map<String, Object>> REQUEST = new AtomicReference<>();
    private static HttpServer server;
    private static AgentCoreKnowledgeBaseApi api;
    private static Client client;
    private static JsonNode contracts;

    @BeforeAll static void setup() throws Exception {
        contracts = JSON.readTree(KnowledgeBaseSdkContractTest.class.getResourceAsStream(
                "/contracts/knowledge-base-20260804.json"));
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            Map<String, Object> captured = new LinkedHashMap<>();
            captured.put("method", exchange.getRequestMethod());
            captured.put("path", exchange.getRequestURI().getRawPath());
            captured.put("query", form(exchange.getRequestURI().getRawQuery()));
            captured.put("body", new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            captured.put("action", exchange.getRequestHeaders().getFirst("x-acs-action"));
            captured.put("version", exchange.getRequestHeaders().getFirst("x-acs-version"));
            captured.put("signed", exchange.getRequestHeaders().containsKey("Authorization"));
            captured.put("bodyHash", exchange.getRequestHeaders().getFirst("x-acs-content-sha256"));
            captured.put("contentType", exchange.getRequestHeaders().getFirst("Content-Type"));
            REQUEST.set(captured);
            boolean error = REPLY.get().has("Code");
            byte[] bytes = JSON.writeValueAsBytes(REPLY.get());
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(error ? 403 : 200, bytes.length);
            try (var out = exchange.getResponseBody()) { out.write(bytes); }
            exchange.close();
        });
        server.start();
        client = spy(new Client(new Config().setAccessKeyId("local-contract-key")
                .setAccessKeySecret("local-contract-secret").setProtocol("http")
                .setRegionId("cn-hangzhou").setEndpoint("127.0.0.1:" + server.getAddress().getPort())));
        AgentCoreClientFactory factory = mock(AgentCoreClientFactory.class);
        when(factory.requireClient()).thenReturn(client);
        api = new AgentCoreKnowledgeBaseSdkApi(factory, JSON);
    }

    @AfterAll static void close() { server.stop(0); }

    @Test void allSeventeenMethodsHavePublishedContracts() {
        assertThat(contracts.size()).isEqualTo(17);
        assertThat(Arrays.stream(AgentCoreKnowledgeBaseApi.class.getMethods()).map(Method::getName))
                .containsExactlyInAnyOrderElementsOf(names().map(n -> Character.toLowerCase(n.charAt(0)) + n.substring(1)).toList());
    }

    @TestFactory Stream<DynamicTest> publishedWireContracts() {
        return names().map(action -> DynamicTest.dynamicTest(action, () -> verify(action)));
    }

    private static Stream<String> names() {
        List<String> names = new ArrayList<>(); contracts.fieldNames().forEachRemaining(names::add); return names.stream();
    }

    private void verify(String action) throws Exception {
        JsonNode contract = contracts.get(action);
        String methodName = Character.toLowerCase(action.charAt(0)) + action.substring(1);
        Method method = Arrays.stream(AgentCoreKnowledgeBaseApi.class.getMethods())
                .filter(m -> m.getName().equals(methodName)).findFirst().orElseThrow();
        String path = contract.get("path").asText();
        List<String> ids = new ArrayList<>();
        var matcher = Pattern.compile("\\{(\\w+)}").matcher(path);
        while (matcher.find()) ids.add(matcher.group(1));
        Map<String, String> expectedQuery = new LinkedHashMap<>();
        ObjectNode body = null;
        ObjectNode query = JSON.createObjectNode();
        for (JsonNode param : contract.get("parameters")) {
            String name = param.get("name").asText();
            if (name.equals("body")) body = (ObjectNode) sample(param.get("schema"));
            else if (param.get("in").asText().equals("query")) {
                JsonNode value = name.equals("clientToken")
                        ? JSON.getNodeFactory().textNode("token +/& 中文") : sample(param.get("schema"));
                expectedQuery.put(name, value.asText());
                if (!name.equals("clientToken")) query.set(name, value);
            }
        }
        Object[] args = new Object[method.getParameterCount()];
        int pathIndex = 0;
        for (int i = 0; i < args.length; i++) {
            Class<?> type = method.getParameterTypes()[i];
            if (pathIndex < ids.size()) {
                String id = ids.get(pathIndex++);
                String value = id.equals("chunkSeq") ? "7" : id + "-contract";
                path = path.replace("{" + id + "}", value);
                args[i] = type == Integer.class ? Integer.valueOf(value) : value;
            } else if (type == String.class) {
                args[i] = expectedQuery.get("clientToken");
            } else {
                JsonNode input = type.getSimpleName().startsWith("List") ? query : body;
                args[i] = JSON.treeToValue(input, type);
            }
        }
        ObjectNode response = (ObjectNode) sample(contract.get("response"));
        response.put("code", "SUCCESS").put("success", true).put("requestId", "upstream-request");
        REPLY.set(response);
        clearInvocations(client);
        Object result = method.invoke(api, args);
        assertThat(mockingDetails(client).getInvocations().stream()
                .filter(call -> call.getMethod().getName().equals(methodName + "WithOptions")))
                .as("generated SDK method for %s", action).hasSize(1);
        Map<String, Object> captured = REQUEST.get();
        assertThat(captured.get("method")).isEqualTo(contract.get("method").asText());
        assertThat(captured.get("path")).isEqualTo(path);
        assertThat(captured.get("query")).isEqualTo(expectedQuery);
        assertThat(captured.get("action")).isEqualTo(action);
        assertThat(captured.get("version")).isEqualTo("2026-08-04");
        assertThat(captured.get("signed")).isEqualTo(true);
        assertThat(captured.get("bodyHash")).isEqualTo(HexFormat.of().formatHex(
                MessageDigest.getInstance("SHA-256").digest(((String) captured.get("body")).getBytes(StandardCharsets.UTF_8))));
        if (body == null) assertThat(captured.get("body")).isEqualTo("");
        else {
            assertThat(captured.get("contentType")).as("SDK form encoding for %s", action)
                    .isEqualTo("application/x-www-form-urlencoded");
            assertThat(form((String) captured.get("body"))).containsOnlyKeys("body");
            assertThat(wireBody()).isEqualTo(body);
        }
        JsonNode expected;
        if (response.has("items")) {
            ObjectNode page = JSON.createObjectNode();
            for (String key : List.of("items", "maxResults", "nextToken", "totalCount")) page.set(key, response.get(key));
            expected = page;
        } else expected = response.get("data");
        assertThat(JSON.readTree(JSON.writeValueAsBytes(result)))
                .isEqualTo(JSON.readTree(JSON.writeValueAsBytes(expected)));
    }

    @Test void lowerErrorCodeMessageStatusAndRequestIdRemainAvailable() throws Exception {
        REPLY.set(JSON.readTree("{\"Code\":\"Forbidden.Original\",\"Message\":\"original lower-layer detail\",\"RequestId\":\"upstream-denied\"}"));
        assertThatThrownBy(() -> api.getKnowledgeBase("ws", "kb"))
                .isInstanceOfSatisfying(TeaException.class, e -> {
                    assertThat(e.getCode()).isEqualTo("Forbidden.Original");
                    assertThat(e.getMessage()).contains("original lower-layer detail");
                    assertThat(e.getStatusCode()).isEqualTo(403);
                    assertThat(e.getData().get("RequestId")).isEqualTo("upstream-denied");
                });
    }

    @Test void patchPreservesExplicitNullDescriptionAndOmitsAnUnsubmittedDescription() throws Exception {
        REPLY.set(JSON.readTree("{\"data\":{\"knowledgeBaseId\":\"kb\"}}"));
        for (String input : List.of("{\"description\":null}",
                "{\"name\":\"renamed\",\"description\":null}", "{\"name\":\"renamed\"}")) {
            UpdateKnowledgeBaseParam body = JSON.readValue(input, UpdateKnowledgeBaseParam.class);
            assertThat(JSON.readTree(JSON.writeValueAsBytes(body))).isEqualTo(JSON.readTree(input));
            api.updateKnowledgeBase("ws", "kb", null, body);
            ObjectNode sdkBody = (ObjectNode) JSON.readTree(input);
            if (sdkBody.has("description") && sdkBody.get("description").isNull()) {
                sdkBody.put("description", "");
            }
            assertThat(wireBody()).isEqualTo(sdkBody);
        }
        var programmatic = new UpdateKnowledgeBaseParam();
        assertThat(JSON.readTree(JSON.writeValueAsBytes(programmatic))).isEqualTo(JSON.readTree("{}"));
        programmatic.setDescription(null);
        assertThat(JSON.readTree(JSON.writeValueAsBytes(programmatic)))
                .isEqualTo(JSON.readTree("{\"description\":null}"));
    }

    @Test void chunkEnabledUpdateMayOmitClientTokenAndKeepsFalse() throws Exception {
        REPLY.set(JSON.readTree("{\"data\":{\"assetId\":\"asset\",\"status\":\"COMPLETED\"}}"));
        UpdateChunkParam body = JSON.readValue("{\"chunkToken\":\"version\",\"enabled\":false}", UpdateChunkParam.class);
        api.updateChunk("ws", "kb", "asset", 1, null, body);
        assertThat(REQUEST.get().get("query")).isEqualTo(Map.of());
        assertThat(wireBody())
                .isEqualTo(JSON.readTree("{\"chunkToken\":\"version\",\"enabled\":false}"));
    }

    private static JsonNode wireBody() throws Exception {
        return JSON.readTree(form((String) REQUEST.get().get("body")).get("body"));
    }

    private static JsonNode sample(JsonNode schema) {
        if (schema.has("enum")) return schema.get("enum").get(0).deepCopy();
        return switch (schema.path("type").asText("object")) {
            case "string" -> JSON.getNodeFactory().textNode("wire +/& 中文");
            case "integer" -> JSON.getNodeFactory().numberNode(7);
            case "number" -> JSON.getNodeFactory().numberNode(0.25);
            case "boolean" -> JSON.getNodeFactory().booleanNode(false);
            case "array" -> JSON.createArrayNode().add(sample(schema.get("items")));
            case "object" -> {
                ObjectNode node = JSON.createObjectNode();
                if (schema.has("properties")) schema.get("properties").fields().forEachRemaining(e -> node.set(e.getKey(), sample(e.getValue())));
                else node.set("sample-key", schema.has("additionalProperties") && schema.get("additionalProperties").isObject()
                        ? sample(schema.get("additionalProperties")) : JSON.getNodeFactory().textNode("sample-value"));
                yield node;
            }
            default -> throw new IllegalArgumentException(schema.toString());
        };
    }

    private static Map<String, String> form(String text) {
        Map<String, String> result = new LinkedHashMap<>();
        if (text == null || text.isEmpty()) return result;
        for (String part : text.split("&")) {
            String[] pair = part.split("=", 2);
            result.put(URLDecoder.decode(pair[0], StandardCharsets.UTF_8), URLDecoder.decode(pair[1], StandardCharsets.UTF_8));
        }
        return result;
    }
}
