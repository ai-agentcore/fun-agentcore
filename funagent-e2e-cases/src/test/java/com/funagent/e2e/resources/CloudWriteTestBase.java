package com.funagent.e2e.resources;

import static org.junit.jupiter.api.Assertions.*;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.databind.node.TextNode;
import com.funagent.e2e.admin.AdminApiTestBase;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.*;
import java.util.function.Predicate;
import okhttp3.*;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;

/** Explicit cloud-write profile only. Owns and cleans only resources created by this test. */
abstract class CloudWriteTestBase extends AdminApiTestBase {
    protected static final OkHttpClient CLOUD_HTTP = new OkHttpClient.Builder()
            .followRedirects(false).callTimeout(Duration.ofMinutes(5)).build();

    static OkHttpClient streamingClient(Duration timeout) {
        return CLOUD_HTTP.newBuilder().readTimeout(Duration.ZERO).callTimeout(timeout).build();
    }
    protected String workspaceId, auth, principal, name;
    protected JsonNode fixtures;
    protected Duration timeout;
    private final Deque<Cleanup> cloudCleanup = new ArrayDeque<>();
    @FunctionalInterface protected interface Action { void run() throws Exception; }
    @FunctionalInterface protected interface Read { JsonNode run() throws Exception; }
    private record Cleanup(String label, Action action) {}

    @BeforeEach void cloudWriteSetup() throws Exception {
        workspaceId = config.cloudWorkspaceId;
        assertFalse(workspaceId.isBlank(), "e2e-cloud-write requires FUNAGENT_E2E_WORKSPACE_ID");
        String path = System.getenv("FUNAGENT_E2E_CLOUD_FIXTURES");
        assertNotNull(path, "e2e-cloud-write requires FUNAGENT_E2E_CLOUD_FIXTURES (JSON file)");
        fixtures = MAPPER.readTree(Files.readString(Path.of(path)));
        timeout = Duration.ofSeconds(fixtures.path("timeoutSeconds").asInt(300));
        assertTrue(!timeout.isZero() && !timeout.isNegative(), "timeoutSeconds must be positive");
        name = "e2e-" + suffix;
        principal = user(group());
        // ALL is intentional: deletion removes creator grants before the platform finishes deleting.
        grants("/manage/users/" + principal, workspaceId, "ALL");
        var limits = new ArrayList<Map<String, Object>>();
        ResourceScenarios.writable().forEach(r -> limits.add(Map.of("resourceType", r.type(), "limit", 5)));
        limits.add(Map.of("resourceType", "KnowledgeBase", "limit", 5));
        limits.add(Map.of("resourceType", "Skill", "limit", 5));
        ok("PUT", "/manage/users/" + principal + "/workspaces/" + query(workspaceId) + "/quota", Map.of("items", limits));
        auth = developer(principal);
    }

    @AfterEach void cleanupCloudFixtures() throws Exception {
        AssertionError failure = new AssertionError("Cloud fixture cleanup failed");
        while (!cloudCleanup.isEmpty()) {
            Cleanup item = cloudCleanup.pop();
            try { item.action.run(); }
            catch (Exception | AssertionError error) {
                failure.addSuppressed(new AssertionError(item.label + ": " + error.getMessage(), error));
                // Preserve parents when a child (for example a source or MCP) could not be removed.
                failure.addSuppressed(new AssertionError("Pending parent cleanup: " + cloudCleanup.stream().map(Cleanup::label).toList()));
                break;
            }
        }
        if (failure.getSuppressed().length != 0) throw failure;
    }

    protected String base(String suffix) {
        return "/developer/workspaces/" + query(workspaceId) + suffix;
    }

    protected JsonNode request(String method, String suffix, Object body) throws Exception {
        return okAs(method, base(suffix), body, auth);
    }

    @Override protected void success(Reply reply) {
        String error = reply.json().path("code").asText() + ": " + reply.json().path("message").asText()
                + "; requestId=" + reply.json().path("requestId").asText();
        assertEquals(200, reply.status(), error);
        assertTrue(reply.json().path("successResponse").asBoolean(), error);
    }

    protected JsonNode fixture(String section, String key, Map<String, String> extra) {
        JsonNode value = fixtures.path(section).path(key);
        assertFalse(value.isMissingNode(), "Missing cloud fixture " + section + "." + key);
        var variables = new LinkedHashMap<>(extra);
        variables.put("name", name); variables.put("workspaceId", workspaceId);
        return render(value.deepCopy(), variables);
    }

    private JsonNode render(JsonNode node, Map<String, String> variables) {
        if (node.isTextual()) {
            String value = node.asText();
            for (var entry : variables.entrySet()) value = value.replace("{{" + entry.getKey() + "}}", entry.getValue());
            return TextNode.valueOf(value);
        }
        if (node.isObject()) {
            var object = (ObjectNode) node;
            List<String> keys = new ArrayList<>(); object.fieldNames().forEachRemaining(keys::add);
            for (String key : keys) object.set(key, render(object.get(key), variables));
        } else if (node.isArray()) {
            var array = (com.fasterxml.jackson.databind.node.ArrayNode) node;
            for (int i = 0; i < array.size(); i++) array.set(i, render(array.get(i), variables));
        }
        return node;
    }

    protected JsonNode await(Read read, Predicate<JsonNode> finished, String operation) throws Exception {
        long deadline = System.nanoTime() + timeout.toNanos();
        JsonNode last;
        do {
            last = read.run();
            if (finished.test(last)) return last;
            // Expected asynchronous progress is polled; HTTP errors still fail immediately.
            String error = "lastError=" + last.path("lastError") + "; error=" + last.path("error");
            assertNotEquals("FAILED", last.path("status").asText(), error);
            assertNotEquals("CreateFailed", last.path("status").asText(), error);
            assertNotEquals("DeleteFailed", last.path("status").asText(), error);
            Thread.sleep(1000);
        } while (System.nanoTime() < deadline);
        fail(operation + " timed out; last status=" + last.path("status") + "; lastError=" + last.path("lastError"));
        return last;
    }

    protected final class Created {
        final String collection, idField, id, path;
        boolean deletionAccepted, cleaned;
        Created(String collection, String idField, String id, String path) {
            this.collection = collection; this.idField = idField; this.id = id; this.path = path;
        }
    }

    protected Created trackCreated(String collection, String idField, String id, String path) {
        Created resource = new Created(collection, idField, id, path);
        cleanup(collection + "/" + id, () -> deleteCreated(resource));
        return resource;
    }

    protected void cleanup(String label, Action action) { cloudCleanup.push(new Cleanup(label, action)); }

    protected void deleteCreated(Created resource) throws Exception {
        if (resource.cleaned) return;
        if (!resource.deletionAccepted) {
            request("DELETE", resource.path, null);
            resource.deletionAccepted = true;
        }
        await(() -> MAPPER.valueToTree(Map.of("present", catalogContains(resource))),
                value -> !value.path("present").asBoolean(), "Delete " + resource.collection + "/" + resource.id);
        resource.cleaned = true;
    }

    private boolean catalogContains(Created resource) throws Exception {
        String path = "/manage/resources/workspaces/" + query(workspaceId) + "/" + resource.collection;
        if (resource.collection.equals("skills")) {
            for (int page = 1, pages = 1; page <= pages; page++) {
                JsonNode result = ok("GET", path + "?pageNo=" + page + "&pageSize=20", null);
                assertTrue(result.path("pageItems").isArray(), "Skill catalog must return pageItems");
                assertTrue(result.path("pagesAvailable").canConvertToInt(), "Skill catalog must return pagesAvailable");
                pages = result.path("pagesAvailable").asInt();
                for (JsonNode item : result.path("pageItems")) if (resource.id.equals(item.path(resource.idField).asText())) return true;
            }
        } else {
            String token = ""; Set<String> seen = new HashSet<>();
            do {
                JsonNode result = ok("GET", path + "?maxResults=20" + (token.isEmpty() ? "" : "&nextToken=" + query(token)), null);
                assertTrue(result.path("items").isArray(), "Catalog must return items");
                for (JsonNode item : result.path("items")) if (resource.id.equals(item.path(resource.idField).asText())) return true;
                token = result.path("nextToken").asText("");
                if (!token.isEmpty()) assertTrue(seen.add(token), "Catalog cursor did not advance");
            } while (!token.isEmpty());
        }
        return false;
    }

    protected JsonNode multipart(String suffix, RequestBody body) throws Exception {
        Request request = new Request.Builder().url(config.getApiUrl(base(suffix))).header("Cookie", auth).post(body).build();
        Reply reply = call(request);
        success(reply);
        return reply.json().path("data");
    }

    protected long createdCount(String type) throws Exception {
        JsonNode page = okAs("GET", base("/quota"), null, auth);
        return find(page.path("items"), "resourceType", type).path("used").asLong();
    }
}
