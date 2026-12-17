package com.funagent.e2e.resources;

import static org.junit.jupiter.api.Assertions.*;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.*;
import java.util.concurrent.*;
import java.time.Duration;
import okhttp3.*;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** Real AG-UI endpoint through FunAgent; does not create or delete the configured Agent. */
@Tag("cloud-write")
class ConversationLifecycleE2ETest extends CloudWriteTestBase {
    private String sessions() { return "/llm-sessions"; }

    @Test void streamTwoTurnsPersistHistoryAndIsolateUsersAndWorkspaces() throws Exception {
        JsonNode spec = fixture("chat", "target", Map.of());
        String agent = text(spec, "agentId"), session = name;
        String prompt = "Reply briefly with the word hello. Synthetic E2E request " + name;
        var messages = new ArrayList<Map<String, String>>();
        messages.add(Map.of("role", "user", "content", prompt));
        String answer = stream(session, name + "-1", agent, messages, spec.path("promptVariables"));
        assertFalse(answer.isBlank(), "Agent must return text, not just RUN_FINISHED");
        messages.add(Map.of("role", "assistant", "content", answer));
        messages.add(Map.of("role", "user", "content", "Reply once more with hello."));
        assertFalse(stream(session, name + "-2", agent, messages, spec.path("promptVariables")).isBlank());
        String path = sessions() + "/" + query(session);
        JsonNode history = await(() -> request("GET", path, null), node -> node.path("messages").size() >= 4, "Persist assistant history");
        assertEquals(workspaceId, text(history, "workspaceId")); assertEquals(agent, text(history, "agentId"));
        assertEquals(prompt, history.path("messages").get(0).path("content").asText());
        assertEquals("assistant", history.path("messages").get(3).path("role").asText());
        JsonNode list = request("GET", sessions() + "?agentId=" + query(agent), null);
        find(list.path("data"), "sessionId", session);
        find(request("GET", sessions() + "/agents", null).path("data"), "agentId", agent);
        String other = user(group()); grants("/manage/users/" + other, workspaceId, "ALL");
        rejected("GET", base(path), null, developer(other), 404);
        ok("PUT", "/manage/users/" + principal + "/workspaces", Map.of("workspaces", List.of(
                workspace(workspaceId, "ALL"), workspace(ws2, "ALL"))));
        rejected("GET", "/developer/workspaces/" + ws2 + path, null, auth, 404);
    }

    @Test void stopAnActiveRunThroughFunAgent() throws Exception {
        JsonNode spec = fixture("chat", "stopTarget", Map.of());
        String agent = text(spec, "agentId"), session = name, run = name + "-stop";
        Duration stopTimeout = Duration.ofSeconds(spec.path("stopTimeoutSeconds").asInt(10));
        assertTrue(!stopTimeout.isZero() && !stopTimeout.isNegative());
        ExecutorService worker = Executors.newSingleThreadExecutor();
        try (AguiTestStream active = openStream(session, run, agent,
                List.of(Map.of("role", "user", "content", AguiTestStream.STOP_PROMPT)), spec.path("promptVariables"))) {
            Future<String> reading = worker.submit(active::read);
            try {
                long deadline = System.nanoTime() + timeout.toNanos();
                while (!active.contentReceived.await(1, TimeUnit.SECONDS)) {
                    if (reading.isDone()) { reading.get(); fail("Stream finished before generating content"); }
                    assertTrue(System.nanoTime() < deadline, "Agent did not start generating content");
                }
                assertFalse(active.hasFinished(), "The fixture must remain active until stop reaches it");
                assertFalse(active.hasStopMarker(), "Fixture emitted a stop acknowledgement before stop was requested");
                request("POST", sessions() + "/" + query(session) + "/runs/" + query(run) + "/stop", null);
                reading.get(stopTimeout.toMillis(), TimeUnit.MILLISECONDS);
                assertTrue(active.hasStopMarker(), "Stop did not reach the active fixture: missing acknowledgement");
                assertTrue(active.hasFinished());
                request("GET", sessions() + "/" + query(session), null);
            } finally { active.close(); reading.cancel(true); }
        } finally { worker.shutdownNow(); }
    }

    private String stream(String session, String run, String agent, List<Map<String, String>> messages,
            JsonNode variables) throws Exception {
        try (AguiTestStream stream = openStream(session, run, agent, messages, variables)) {
            return stream.read();
        }
    }

    private AguiTestStream openStream(String session, String run, String agent,
            List<Map<String, String>> messages, JsonNode variables) throws Exception {
        var body = MAPPER.createObjectNode().put("agentId", agent).put("runId", run);
        body.set("messages", MAPPER.valueToTree(messages));
        if (!variables.isMissingNode()) body.set("promptVariables", variables);
        var request = new Request.Builder().url(config.getApiUrl(base(sessions() + "/" + query(session) + "/chat")))
                .header("Cookie", auth).header("Accept", "text/event-stream, application/json")
                .post(RequestBody.create(MAPPER.writeValueAsString(body), JSON)).build();
        return new AguiTestStream(streamingClient(timeout), request, run);
    }
}
