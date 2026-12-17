package com.funagent.service.impl;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.aliyun.tea.TeaException;
import com.aliyun.eventbridge20200401.Client;
import com.aliyun.teaopenapi.models.Config;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.funagent.client.EventBridgeClientFactory;
import com.funagent.core.exception.BusinessException;
import com.funagent.dto.params.agentcore.knowledgebasesource.*;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.junit.jupiter.api.*;

class KnowledgeBaseSourceSdkApiTest {
    private static final ObjectMapper JSON = new ObjectMapper();
    private HttpServer server;
    private KnowledgeBaseSourceSdkApi api;
    private final List<Map<String, String>> calls = new ArrayList<>();
    private boolean foreign;
    private boolean rejected;
    private String rejectedAction;
    private Client sdk;

    @BeforeEach void setup() throws Exception {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            Map<String, String> params = form(exchange.getRequestURI().getRawQuery());
            params.putAll(form(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8)));
            String action = exchange.getRequestHeaders().getFirst("x-acs-action");
            params.put("_action", action);
            params.put("_version", exchange.getRequestHeaders().getFirst("x-acs-version"));
            calls.add(params);
            boolean rejected = this.rejected || action.equals(rejectedAction);
            Map<String, Object> response = new LinkedHashMap<>();
            response.put("Success", !rejected); response.put("Code", rejected ? "Original.Source.Error" : "Success");
            response.put("RequestId", "source-upstream-request"); response.put("Message", rejected ? "original source failure detail" : "success");
            if (!rejected) {
                if (action.equals("CreateEventStreaming")) response.put("Data", Map.of("EventStreamingARN", "acs:eventbridge:stream/source"));
                if (action.equals("GetEventStreaming")) response.put("Data", source(foreign ? "other-kb" : "kb"));
                if (action.equals("ListEventStreamings")) response.put("Data", Map.of("EventStreamings", List.of(source("kb"), source("other-kb")), "NextToken", "next-source", "Total", 2));
            }
            byte[] bytes = JSON.writeValueAsBytes(response);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, bytes.length);
            try (var out = exchange.getResponseBody()) { out.write(bytes); }
            exchange.close();
        });
        server.start();
        var factory = mock(EventBridgeClientFactory.class);
        sdk = spy(new Client(new Config().setAccessKeyId("local-source-key")
                .setAccessKeySecret("local-source-secret").setProtocol("http")
                .setEndpoint("127.0.0.1:" + server.getAddress().getPort())));
        when(factory.requireClient()).thenReturn(sdk);
        api = new KnowledgeBaseSourceSdkApi(factory, JSON);
    }
    @AfterEach void close() { server.stop(0); }

    @Test void createUsesNativeFeishuAndKnowledgeBaseSinkContractsAndRepeatListTags() throws Exception {
        CreateKnowledgeBaseSourceParam body = JSON.readValue("""
            {"eventStreamingName":"source +中文","roleName":"sink-role","source":{
            "sourceFeiShuDocsParameters":{"appId":"app","appSecret":"test-only-secret","knowledgeSpaceName":"docs"}}}
            """, CreateKnowledgeBaseSourceParam.class);
        var result = api.createSource("ws", "kb", body);
        assertThat(result.getEventStreamingARN()).isEqualTo("acs:eventbridge:stream/source");
        verify(sdk).createEventStreamingWithOptions(any(), any());
        Map<String, String> wire = calls.get(0);
        assertThat(wire.get("_action")).isEqualTo("CreateEventStreaming");
        assertThat(wire.get("_version")).isEqualTo("2020-04-01");
        assertThat(wire.get("EventStreamingName")).isEqualTo("source +中文");
        assertThat(wire).containsEntry("Tags.1.Key", "agentcore:workspaceId").containsEntry("Tags.1.Value", "ws")
                .containsEntry("Tags.2.Key", "agentcore:knowledgeBaseId").containsEntry("Tags.2.Value", "kb");
        JsonNode source = JSON.readTree(wire.get("Source"));
        assertThat(source.at("/SourceFeiShuDocsParameters/AppId").asText()).isEqualTo("app");
        assertThat(source.at("/SourceFeiShuDocsParameters/AppSecret").asText()).isEqualTo("test-only-secret");
        assertThat(source.at("/SourceFeiShuDocsParameters/LoadMode").asText()).isEqualTo("single");
        JsonNode sink = JSON.readTree(wire.get("Sink"));
        assertThat(sink.at("/SinkAgentCoreKnowledgeBaseParameters/WorkspaceId").asText()).isEqualTo("ws");
        assertThat(sink.at("/SinkAgentCoreKnowledgeBaseParameters/KnowledgeBaseId").asText()).isEqualTo("kb");
        assertThat(sink.at("/SinkAgentCoreKnowledgeBaseParameters/RoleName").asText()).isEqualTo("sink-role");
        assertThat(JSON.readTree(wire.get("RunOptions")).get("ErrorsTolerance").asText()).isEqualTo("NONE");
    }

    @Test void ossIsDeliveredAsWholeBinaryDocumentAndFalseOptionsAreNotLost() throws Exception {
        var body = JSON.readValue("""
            {"eventStreamingName":"oss-source","roleName":"sink-role","source":{
            "sourceOSSParameters":{"bucketName":"bucket","prefix":"docs/","roleName":"read-role","fileExtensions":["pdf"]}}}
            """, CreateKnowledgeBaseSourceParam.class);
        api.createSource("ws", "kb", body);
        JsonNode source = JSON.readTree(calls.get(0).get("Source")).get("SourceOSSParameters");
        assertThat(source.get("LoadFormat").asText()).isEqualTo("binary");
        assertThat(source.get("LoadMode").asText()).isEqualTo("single");
        assertThat(source.get("FileExtensions").get(0).asText()).isEqualTo("pdf");
        assertThat(source.get("RoleName").asText()).isEqualTo("read-role");
    }

    @Test void listPreservesCursorAndFiltersOutAnotherKnowledgeBaseEvenIfReturnedUpstream() throws Exception {
        var query = new ListKnowledgeBaseSourcesParam(); query.setMaxResults(20); query.setNextToken("cursor +/&");
        var result = api.listSources("ws", "kb", query);
        verify(sdk).listEventStreamingsWithOptions(any(), any());
        assertThat(result.getItems()).hasSize(1);
        assertThat(result.getNextToken()).isEqualTo("next-source");
        assertThat(result.getTotalCount()).isNull();
        assertThat(calls.get(0)).containsEntry("Limit", "20").containsEntry("NextToken", "cursor +/&")
                .containsEntry("Tags.2.Value", "kb");
    }

    @Test void getUpdateStartPauseAndDeleteUseExistingTargetAndDoNotStartImplicitly() throws Exception {
        assertThat(api.getSource("ws", "kb", "source").getEventStreamingName()).isEqualTo("source");
        var body = JSON.readValue("""
            {"roleName":"new-role","source":{"sourceFeiShuDocsParameters":{"appId":"app","knowledgeSpaceName":"docs"}}}
            """, UpdateKnowledgeBaseSourceParam.class);
        api.updateSource("ws", "kb", "source", body);
        api.startSource("ws", "kb", "source");
        api.pauseSource("ws", "kb", "source");
        api.deleteSource("ws", "kb", "source");
        verify(sdk, times(5)).getEventStreamingWithOptions(any(), any());
        verify(sdk).updateEventStreamingWithOptions(any(), any());
        verify(sdk).startEventStreamingWithOptions(any(), any());
        verify(sdk).pauseEventStreamingWithOptions(any(), any());
        verify(sdk).deleteEventStreamingWithOptions(any(), any());
        assertThat(calls.stream().map(c -> c.get("_action"))).containsExactly(
                "GetEventStreaming", "GetEventStreaming", "UpdateEventStreaming", "GetEventStreaming",
                "StartEventStreaming", "GetEventStreaming", "PauseEventStreaming", "GetEventStreaming", "DeleteEventStreaming");
        var update = calls.get(2);
        assertThat(JSON.readTree(update.get("Source")).at("/SourceFeiShuDocsParameters").has("AppSecret")).isFalse();
        assertThat(JSON.readTree(update.get("Sink")).at("/SinkAgentCoreKnowledgeBaseParameters/RoleName").asText()).isEqualTo("new-role");
    }

    @Test void sourceFromAnotherKnowledgeBaseCannotBeReadOrMutated() throws Exception {
        foreign = true;
        var body = JSON.readValue("{\"roleName\":\"role\",\"source\":{}}", UpdateKnowledgeBaseSourceParam.class);
        assertThatThrownBy(() -> api.getSource("ws", "kb", "foreign")).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> api.updateSource("ws", "kb", "foreign", body)).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> api.startSource("ws", "kb", "foreign")).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> api.pauseSource("ws", "kb", "foreign")).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> api.deleteSource("ws", "kb", "foreign")).isInstanceOf(BusinessException.class);
        assertThat(calls).allSatisfy(c -> assertThat(c.get("_action")).isEqualTo("GetEventStreaming"));
    }

    @Test void businessFailureInsideHttp200KeepsOriginalErrorAndRequestId() {
        rejected = true;
        assertThatThrownBy(() -> api.getSource("ws", "kb", "source"))
                .isInstanceOfSatisfying(TeaException.class, e -> {
                    assertThat(e.getCode()).isEqualTo("Original.Source.Error");
                    assertThat(e.getMessage()).isEqualTo("original source failure detail");
                    assertThat(e.getStatusCode()).isEqualTo(200);
                    assertThat(e.getData().get("RequestId")).isEqualTo("source-upstream-request");
                });
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(strings = {"Create", "List", "Get", "Update", "Start", "Pause", "Delete"})
    void everySdkActionPreservesBusinessFailures(String action) throws Exception {
        rejectedAction = action.equals("List") ? "ListEventStreamings" : action + "EventStreaming";
        var create = JSON.readValue("{\"eventStreamingName\":\"source\",\"roleName\":\"role\",\"source\":{}}", CreateKnowledgeBaseSourceParam.class);
        var update = JSON.readValue("{\"roleName\":\"role\",\"source\":{}}", UpdateKnowledgeBaseSourceParam.class);
        assertThatThrownBy(() -> {
            switch (action) {
                case "Create" -> api.createSource("ws", "kb", create);
                case "List" -> api.listSources("ws", "kb", new ListKnowledgeBaseSourcesParam());
                case "Get" -> api.getSource("ws", "kb", "source");
                case "Update" -> api.updateSource("ws", "kb", "source", update);
                case "Start" -> api.startSource("ws", "kb", "source");
                case "Pause" -> api.pauseSource("ws", "kb", "source");
                case "Delete" -> api.deleteSource("ws", "kb", "source");
            }
        }).isInstanceOfSatisfying(TeaException.class, error -> {
            assertThat(error.getCode()).isEqualTo("Original.Source.Error");
            assertThat(error.getMessage()).isEqualTo("original source failure detail");
            assertThat(error.getData()).containsEntry("RequestId", "source-upstream-request");
        });
    }

    @Test void nestedRunOptionsSurviveGeneratedSdkSerialization() throws Exception {
        var create = JSON.readValue("""
            {"eventStreamingName":"source","roleName":"role","source":{"sourceOSSParameters":{"bucketName":"bucket"}},
             "runOptions":{"maximumTasks":4,"errorsTolerance":"ALL","throttling":0,
              "retryStrategy":{"maximumRetryAttempts":0,"maximumEventAgeInSeconds":60,"pushRetryStrategy":"BACKOFF_RETRY"},
              "batchWindow":{"countBasedWindow":1,"timeBasedWindow":0},
              "deadLetterQueue":{"arn":"acs:test:dlq","network":"PublicNetwork","vpcId":"vpc","vSwitchIds":"switch","securityGroupId":"sg"},
              "businessOption":{"businessMode":"mode","minCapacityUnitCount":1,"maxCapacityUnitCount":2}}}
            """, CreateKnowledgeBaseSourceParam.class);
        api.createSource("ws", "kb", create);
        var options = JSON.readTree(calls.get(0).get("RunOptions"));
        assertThat(options.get("MaximumTasks").asInt()).isEqualTo(4);
        assertThat(options.get("Throttling").asInt()).isZero();
        assertThat(options.at("/RetryStrategy/MaximumRetryAttempts").asInt(-1)).isZero();
        assertThat(options.at("/RetryStrategy/MaximumEventAgeInSeconds").asInt()).isEqualTo(60);
        assertThat(options.at("/BatchWindow/TimeBasedWindow").asInt(-1)).isZero();
        assertThat(options.at("/DeadLetterQueue/VSwitchIds").asText()).isEqualTo("switch");
        assertThat(options.at("/BusinessOption/MaxCapacityUnitCount").asInt()).isEqualTo(2);
    }

    private static Map<String, Object> source(String kb) {
        return Map.of("EventStreamingName", "source", "Status", "RUNNING", "Sink",
                Map.of("SinkAgentCoreKnowledgeBaseParameters", Map.of("WorkspaceId", "ws", "KnowledgeBaseId", kb, "RoleName", "role")));
    }
    private static Map<String, String> form(String value) {
        Map<String, String> result = new LinkedHashMap<>();
        if (value == null || value.isEmpty()) return result;
        for (String p : value.split("&")) { String[] pair = p.split("=", 2);
            result.put(URLDecoder.decode(pair[0], StandardCharsets.UTF_8), URLDecoder.decode(pair[1], StandardCharsets.UTF_8)); }
        return result;
    }
}
