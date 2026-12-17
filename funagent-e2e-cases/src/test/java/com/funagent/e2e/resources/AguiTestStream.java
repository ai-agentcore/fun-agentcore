package com.funagent.e2e.resources;

import static org.junit.jupiter.api.Assertions.*;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicBoolean;
import okhttp3.*;

/** One actual HTTP stream; the owning test can cancel its socket even while a reader is blocked. */
final class AguiTestStream implements AutoCloseable {
    static final String STOP_PROMPT = "__funagent_e2e_wait_for_stop__";
    static final String STOPPED_MARKER = "__FUNAGENT_E2E_STOPPED__";
    private static final ObjectMapper JSON = new ObjectMapper();
    private final Call call;
    private final String runId;
    private final StringBuilder content = new StringBuilder();
    final CountDownLatch contentReceived = new CountDownLatch(1);
    private final AtomicBoolean finished = new AtomicBoolean();
    private final AtomicBoolean stopMarkerSeen = new AtomicBoolean();

    AguiTestStream(OkHttpClient client, Request request, String runId) {
        this.call = client.newCall(request); this.runId = runId;
    }

    String read() throws Exception {
        try (Response response = call.execute()) {
            if (!response.isSuccessful()) fail("HTTP " + response.code() + ": " + response.body().string());
            assertEquals(runId, response.header("X-FunAgent-Run-ID"));
            assertTrue(response.header("Content-Type", "").startsWith("text/event-stream"));
            try (var reader = new BufferedReader(new InputStreamReader(response.body().byteStream(), StandardCharsets.UTF_8))) {
                String line; StringBuilder data = new StringBuilder();
                while ((line = reader.readLine()) != null) {
                    if (line.isEmpty()) { event(data); data.setLength(0); }
                    else if (line.startsWith("data:")) {
                        if (data.length() > 0) data.append('\n');
                        data.append(line.substring(5).stripLeading());
                    }
                }
                if (data.length() > 0) event(data);
            }
        }
        assertTrue(finished.get(), "Stream ended without RUN_FINISHED");
        return content.toString();
    }

    boolean hasFinished() { return finished.get(); }
    boolean hasStopMarker() { return stopMarkerSeen.get(); }

    private void event(StringBuilder data) throws Exception {
        if (data.length() == 0) return;
        JsonNode event = JSON.readTree(data.toString());
        assertNotEquals("RUN_ERROR", event.path("type").asText(), event.toString());
        if ("TEXT_MESSAGE_CONTENT".equals(event.path("type").asText())) {
            content.append(event.path("delta").asText());
            if (content.indexOf(STOPPED_MARKER) >= 0) stopMarkerSeen.set(true);
            contentReceived.countDown();
        }
        if ("RUN_FINISHED".equals(event.path("type").asText())) finished.set(true);
    }

    @Override public void close() { call.cancel(); }
}
