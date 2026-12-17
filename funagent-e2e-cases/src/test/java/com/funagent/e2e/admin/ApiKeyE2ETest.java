package com.funagent.e2e.admin;

import static org.junit.jupiter.api.Assertions.*;

import com.fasterxml.jackson.databind.JsonNode;

import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Map;

@Tag("management")
class ApiKeyE2ETest extends AdminApiTestBase {
    @Test
    void createListRenameDisableEnableDelete() throws Exception {
        JsonNode created =
                ok("POST", "/admins/api-keys", Map.of("name", "e2e-" + suffix, "expireDays", 1));
        String id = text(created, "id"),
                key = text(created, "apiKey"),
                path = "/admins/api-keys/" + id;
        track(path);
        assertTrue(key.startsWith("fak_"));
        JsonNode listed = find(ok("GET", "/admins/api-keys", null), "id", id);
        assertTrue(
                listed.path("apiKey").isMissingNode() || listed.path("apiKey").isNull(),
                "List must not return the full API key");
        okAs("GET", "/admins", null, "Bearer " + key);
        ok("PATCH", path, Map.of("name", "renamed-" + suffix, "status", 0));
        legacyAdminDenied("GET", "/admins", null, "Bearer " + key);
        assertEquals(
                "renamed-" + suffix,
                find(ok("GET", "/admins/api-keys", null), "id", id).path("name").asText());
        ok("PATCH", path, Map.of("status", 1));
        okAs("GET", "/admins", null, "Bearer " + key);
        ok("DELETE", path, null);
        legacyAdminDenied("GET", "/admins", null, "Bearer " + key);
    }

    @Test
    void validatesCreationAndUpdate() throws Exception {
        rejected("POST", "/admins/api-keys", Map.of("name", ""), admin, 400);
        rejected(
                "POST",
                "/admins/api-keys",
                Map.of("name", "bad-expiry", "expireDays", -1),
                admin,
                400);
        rejected("PATCH", "/admins/api-keys/missing", Map.of("status", 2), admin, 400);
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "GET /admins/api-keys",
                "POST /admins/api-keys",
                "PATCH /admins/api-keys/missing",
                "DELETE /admins/api-keys/missing"
            })
    void requiresAdmin(String route) throws Exception {
        String[] p = route.split(" ", 2);
        legacyAdminDenied(
                p[0], p[1], p[0].equals("POST") ? Map.of("name", "e2e-anonymous") : null, null);
    }
}
