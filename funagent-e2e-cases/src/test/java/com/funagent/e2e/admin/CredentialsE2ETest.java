package com.funagent.e2e.admin;

import static org.junit.jupiter.api.Assertions.*;

import com.fasterxml.jackson.databind.JsonNode;

import org.junit.jupiter.api.*;

import java.util.Map;

/** Run separately against an empty, disposable DB. It intentionally leaves dummy credentials. */
@Tag("isolated-settings")
class CredentialsE2ETest extends AdminApiTestBase {
    @Test
    void savesAndMasksCredentials() throws Exception {
        JsonNode before = ok("GET", "/system/settings/credentials", null);
        assertTrue(
                before.path("accessKey").isNull(),
                "This test requires a fresh DB without cloud credentials");
        ok(
                "PUT",
                "/system/settings/credentials",
                Map.of(
                        "accessKey",
                        "E2EAK1234567890123456",
                        "accessSecret",
                        "E2E-only-dummy-secret",
                        "aliyunUid",
                        "1234567890123456"));
        JsonNode saved = ok("GET", "/system/settings/credentials", null);
        assertTrue(saved.path("accessKey").asText().contains("*"));
        assertFalse(saved.path("accessSecret").asText().contains("E2E-only"));
        assertEquals("1234567890123456", saved.path("aliyunUid").asText());
    }
}
