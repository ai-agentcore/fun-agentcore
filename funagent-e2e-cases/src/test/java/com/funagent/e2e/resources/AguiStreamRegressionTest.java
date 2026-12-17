package com.funagent.e2e.resources;

import static org.junit.jupiter.api.Assertions.*;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.funagent.e2e.config.E2eConfig;
import com.sun.net.httpserver.HttpServer;
import java.io.*;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import okhttp3.*;
import org.junit.jupiter.api.Test;

/** Loopback-only regressions: no FunAgent database, cloud SDK or external Agent. */
class AguiStreamRegressionTest {
    private static final ObjectMapper TEST_JSON = new ObjectMapper();

    @Test void aHealthyStreamCanBeIdleLongerThanTenSeconds() throws Exception {
        try (Fixture fixture = new Fixture(11_000, false, false);
                AguiTestStream stream = open(fixture, Duration.ofSeconds(15))) {
            assertEquals("tick", stream.read());
        }
    }

    @Test void totalTimeoutUsesConfiguredDeadline() throws Exception {
        try (Fixture fixture = new Fixture(1000, false, false);
                AguiTestStream stream = open(fixture, Duration.ofMillis(150))) {
            assertThrows(InterruptedIOException.class, stream::read);
        }
    }

    @Test void cancelClosesAnActivelyReadSocket() throws Exception {
        try (Fixture fixture = new Fixture(0, true, true);
                AguiTestStream stream = open(fixture, Duration.ofSeconds(30))) {
            ExecutorService worker = Executors.newSingleThreadExecutor();
            Future<String> reading = worker.submit(stream::read);
            try {
                assertTrue(stream.contentReceived.await(2, TimeUnit.SECONDS));
                stream.close();
                ExecutionException error = assertThrows(ExecutionException.class, () -> reading.get(2, TimeUnit.SECONDS));
                assertInstanceOf(IOException.class, error.getCause());
            } finally { stream.close(); reading.cancel(true); worker.shutdownNow(); }
        }
    }

    @Test void successfulStopRequiresTheFixtureAcknowledgement() throws Exception {
        try (Fixture fixture = new Fixture(0, true, true)) {
            new StopHarness(fixture).stopAnActiveRunThroughFunAgent();
            assertTrue(fixture.stopCalled.get()); assertTrue(fixture.stopped.get());
        }
    }

    @Test void aNoOpStopCannotPassEvenWhenTheStreamNaturallyFinishes() throws Exception {
        try (Fixture fixture = new Fixture(0, true, false)) {
            assertThrows(AssertionError.class, () -> new StopHarness(fixture).stopAnActiveRunThroughFunAgent());
            assertTrue(fixture.stopCalled.get()); assertFalse(fixture.stopped.get());
        }
    }

    private AguiTestStream open(Fixture fixture, Duration timeout) throws Exception {
        Request request = new Request.Builder().url(fixture.url())
                .post(RequestBody.create("{\"runId\":\"run\"}", MediaType.get("application/json"))).build();
        return new AguiTestStream(CloudWriteTestBase.streamingClient(timeout), request, "run");
    }

    private static final class StopHarness extends ConversationLifecycleE2ETest {
        private final Fixture fixture;
        StopHarness(Fixture fixture) {
            this.fixture = fixture;
            config = new E2eConfig(Map.of("FUNAGENT_BASE_URL", fixture.url()));
            workspaceId = "local"; auth = "local-only"; name = "e2e-regression";
            timeout = Duration.ofSeconds(3);
        }
        @Override protected JsonNode fixture(String section, String key, Map<String, String> extra) {
            return TEST_JSON.valueToTree(Map.of("agentId", "test-agent", "promptVariables", Map.of(), "stopTimeoutSeconds", 1));
        }
        @Override protected JsonNode request(String method, String path, Object body) {
            if (path.endsWith("/stop")) {
                fixture.stopCalled.set(true);
                if (fixture.applyStop) fixture.stopped.set(true);
                fixture.stopReceived.countDown();
            }
            return TEST_JSON.createObjectNode();
        }
    }

    private static final class Fixture implements AutoCloseable {
        private final HttpServer server;
        private final ExecutorService workers = Executors.newCachedThreadPool();
        private final AtomicBoolean stopped = new AtomicBoolean(), stopCalled = new AtomicBoolean();
        private final CountDownLatch stopReceived = new CountDownLatch(1);
        private final boolean applyStop;
        Fixture(long delayMillis, boolean tickFirst, boolean applyStop) throws IOException {
            this.applyStop = applyStop;
            server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            server.setExecutor(workers);
            server.createContext("/", exchange -> {
                String run = TEST_JSON.readTree(exchange.getRequestBody()).path("runId").asText();
                exchange.getResponseHeaders().set("Content-Type", "text/event-stream");
                exchange.getResponseHeaders().set("X-FunAgent-Run-ID", run);
                exchange.sendResponseHeaders(200, 0);
                try (var out = exchange.getResponseBody()) {
                    write(out, "RUN_STARTED", "");
                    if (tickFirst) write(out, "TEXT_MESSAGE_CONTENT", "tick");
                    long until = System.nanoTime() + Duration.ofMillis(delayMillis).toNanos();
                    if (applyStop) {
                        while (!stopped.get()) Thread.sleep(10);
                        write(out, "TEXT_MESSAGE_CONTENT", AguiTestStream.STOPPED_MARKER);
                    } else {
                        if (tickFirst) stopReceived.await();
                        else while (System.nanoTime() < until) Thread.sleep(10);
                        if (!tickFirst) write(out, "TEXT_MESSAGE_CONTENT", "tick");
                    }
                    write(out, "RUN_FINISHED", "");
                } catch (InterruptedException error) { Thread.currentThread().interrupt(); }
                catch (IOException ignored) { /* Expected when the regression cancels its actual socket. */ }
                finally { exchange.close(); }
            });
            server.start();
        }
        String url() { return "http://127.0.0.1:" + server.getAddress().getPort(); }
        void write(OutputStream out, String type, String delta) throws IOException {
            out.write(("data: " + TEST_JSON.writeValueAsString(Map.of("type", type, "delta", delta)) + "\n\n").getBytes(StandardCharsets.UTF_8));
            out.flush();
        }
        @Override public void close() { server.stop(0); workers.shutdownNow(); }
    }
}
