package com.funagent.e2e.admin;

import static org.junit.jupiter.api.Assertions.*;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.funagent.e2e.config.E2eConfig;

import okhttp3.*;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;

import java.io.IOException;
import java.time.Duration;
import java.util.*;

/** Same HTTP boundary as the old suite; no Spring context, repositories or SDK mocks. */
public abstract class AdminApiTestBase {
    protected static final ObjectMapper MAPPER = new ObjectMapper();
    protected static final MediaType JSON = MediaType.get("application/json; charset=utf-8");
    private static final OkHttpClient HTTP =
            new OkHttpClient.Builder()
                    .followRedirects(false)
                    .callTimeout(Duration.ofSeconds(90))
                    .build();
    protected E2eConfig config;
    protected String admin;
    protected final String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 16);
    protected final String ws = "e2e-workspace-" + suffix;
    protected final String ws2 = ws + "-other";
    protected final String password = "E2e-password-123!";
    private final Deque<String> cleanupPaths = new ArrayDeque<>();

    @BeforeEach
    void loginAdmin() throws Exception {
        config = new E2eConfig();
        admin =
                login(
                        "/admins/login",
                        Map.of("username", config.adminUsername, "password", config.adminPassword),
                        "auth_token_admin");
        // The first group is the undeletable system default. Seed it separately so
        // every actual test group can be cleaned, even on a completely empty DB.
        if (ok("GET", "/user-groups?pageNumber=1&pageSize=1", null).path("total").asLong() == 0) {
            ok(
                    "POST",
                    "/user-groups",
                    Map.of(
                            "name",
                            "e2e-system-default",
                            "description",
                            "Disposable E2E database baseline"));
        }
    }

    @AfterEach
    void cleanupFixtures() throws Exception {
        List<String> errors = new ArrayList<>();
        while (!cleanupPaths.isEmpty()) {
            String path = cleanupPaths.pop();
            try {
                Reply reply = call("DELETE", path, null, admin);
                if (reply.status != 200 && reply.status != 404)
                    errors.add(path + ": HTTP " + reply.status);
            } catch (Exception e) {
                errors.add(path + ": " + e.getClass().getSimpleName());
            }
        }
        assertTrue(errors.isEmpty(), "Fixture cleanup failed: " + errors);
    }

    protected void track(String path) {
        cleanupPaths.push(path);
    }

    protected String group() throws Exception {
        JsonNode data =
                ok(
                        "POST",
                        "/user-groups",
                        Map.of(
                                "name",
                                "e2e-" + UUID.randomUUID(),
                                "description",
                                "API E2E fixture"));
        String id = text(data, "id");
        track("/user-groups/" + id);
        return id;
    }

    protected String user(String group) throws Exception {
        return createUser(group, Map.of());
    }

    protected String createUser(String group, Map<String, Object> extra) throws Exception {
        Map<String, Object> body =
                new LinkedHashMap<>(
                        Map.of(
                                "username",
                                "e2e-" + UUID.randomUUID(),
                                "email",
                                "e2e-" + UUID.randomUUID() + "@example.com",
                                "userGroupId",
                                group,
                                "initialPassword",
                                password));
        body.putAll(extra);
        String id = text(ok("POST", "/manage/users", body), "id");
        track("/manage/users/" + id);
        return id;
    }

    protected String developer(String id) throws Exception {
        String email = text(ok("GET", "/manage/users/" + id, null), "email");
        return login(
                "/developer/login",
                Map.of("email", email, "password", password),
                "auth_token_developer");
    }

    protected String login(String path, Object body, String cookieName) throws Exception {
        Reply reply = call("POST", path, body, null);
        success(reply);
        return reply.cookies.stream()
                .filter(c -> c.startsWith(cookieName + "="))
                .map(c -> c.split(";", 2)[0])
                .findFirst()
                .orElseThrow(() -> new AssertionError("Missing " + cookieName));
    }

    protected JsonNode ok(String method, String path, Object body) throws Exception {
        return okAs(method, path, body, admin);
    }

    protected JsonNode okAs(String method, String path, Object body, String auth) throws Exception {
        Reply reply = call(method, path, body, auth);
        success(reply);
        return reply.json.path("data");
    }

    protected Reply call(String method, String path, Object body, String auth) throws IOException {
        RequestBody payload =
                body == null ? null : RequestBody.create(MAPPER.writeValueAsString(body), JSON);
        if (payload == null && Set.of("POST", "PUT", "PATCH").contains(method))
            payload = RequestBody.create("{}", JSON);
        Request.Builder builder =
                new Request.Builder().url(config.getApiUrl(path)).method(method, payload);
        if (auth != null)
            builder.header(auth.startsWith("Bearer ") ? "Authorization" : "Cookie", auth);
        return call(builder.build());
    }

    protected Reply call(Request request) throws IOException {
        try (Response response = HTTP.newCall(request).execute()) {
            String raw = response.body() == null ? "" : response.body().string();
            // Never include response bodies in failure messages (credentials, keys and cookies).
            JsonNode json = raw.isBlank() ? MAPPER.nullNode() : MAPPER.readTree(raw);
            return new Reply(response.code(), json, response.headers("Set-Cookie"));
        }
    }

    protected void success(Reply reply) {
        assertEquals(
                200, reply.status, "HTTP status; error code=" + reply.json.path("code").asText());
        assertTrue(
                reply.json.path("successResponse").asBoolean(), "Response must indicate success");
        assertEquals("200", reply.json.path("code").asText());
    }

    protected void rejected(String method, String path, Object body, String auth, int... statuses)
            throws Exception {
        Reply reply = call(method, path, body, auth);
        assertTrue(
                Arrays.stream(statuses).anyMatch(s -> s == reply.status),
                "Unexpected HTTP " + reply.status + " for " + method + " " + path);
        assertFalse(reply.json.path("successResponse").asBoolean());
    }

    /** /admins method-security errors are mapped to 500 by ExceptionAdvice. */
    protected void legacyAdminDenied(String method, String path, Object body, String auth)
            throws Exception {
        Reply reply = call(method, path, body, auth);
        assertEquals(500, reply.status);
        assertEquals("INTERNAL_ERROR", reply.json.path("code").asText());
        assertTrue(
                reply.json.path("message").asText().contains("不允许访问"),
                "Expected the specific legacy access-denied response");
        assertFalse(reply.json.path("successResponse").asBoolean());
    }

    protected static String text(JsonNode node, String field) {
        assertTrue(
                node.path(field).isTextual() && !node.path(field).asText().isBlank(),
                "Missing field " + field);
        return node.path(field).asText();
    }

    protected static JsonNode find(JsonNode array, String field, String value) {
        assertTrue(array.isArray(), "Expected an array for " + field);
        for (JsonNode item : array) if (value.equals(item.path(field).asText())) return item;
        throw new AssertionError("Expected matching " + field + " in response");
    }

    protected static Map<String, Object> workspace(String id, String mode) {
        return Map.of("workspaceId", id, "accessMode", mode);
    }

    protected void grants(String principal, String id, String mode) throws Exception {
        ok("PUT", principal + "/workspaces", Map.of("workspaces", List.of(workspace(id, mode))));
    }

    protected static Map<String, Object> resourceGrant(String workspaceId, String id) {
        return Map.of(
                "workspaceId",
                workspaceId,
                "selectedResources",
                Map.of("managedAgentIds", List.of(id)),
                "resourceDetails",
                List.of(
                        Map.of(
                                "resourceType",
                                "ManagedAgent",
                                "resourceId",
                                id,
                                "resourceName",
                                "E2E Agent")));
    }

    protected static Map<String, Object> quota(String type, long limit) {
        return Map.of("items", List.of(Map.of("resourceType", type, "limit", limit)));
    }

    protected static String query(String value) {
        return java.net.URLEncoder.encode(value, java.nio.charset.StandardCharsets.UTF_8);
    }

    protected record Reply(int status, JsonNode json, List<String> cookies) {}
}
