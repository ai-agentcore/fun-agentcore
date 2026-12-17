package com.funagent.e2e.admin;

import static org.junit.jupiter.api.Assertions.*;

import com.fasterxml.jackson.databind.JsonNode;

import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.*;

@Tag("management")
class SystemE2ETest extends AdminApiTestBase {
    @ParameterizedTest
    @ValueSource(
            strings = {
                "/system/version",
                "/system/announcements",
                "/system/settings/email",
                "/system/settings/credentials",
                "/system/settings/database",
                "/system/settings/auth/registration",
                "/system/settings/auth/sso",
                "/auth-config",
                "/auth-config/wecom",
                "/auth-config/feishu",
                "/auth-config/dingtalk"
            })
    void readsConfiguration(String path) throws Exception {
        assertFalse(ok("GET", path, null).isMissingNode());
    }

    @Test
    void registrationAliasesUpdateSameSetting() throws Exception {
        JsonNode before = ok("GET", "/system/settings/auth/registration", null);
        try {
            for (boolean enabled : new boolean[] {true, false}) {
                ok(
                        "PUT",
                        "/auth-config/allow-registration",
                        Map.of("allowUserRegistration", enabled));
                assertEquals(
                        enabled,
                        ok("GET", "/system/settings/auth/registration", null)
                                .path("allowUserRegistration")
                                .asBoolean());
            }
        } finally {
            ok("PUT", "/system/settings/auth/registration", before);
        }
        rejected("PUT", "/auth-config/allow-registration", Map.of(), admin, 400);
    }

    @Test
    void emailConfigurationRoundTripWithoutSendingMail() throws Exception {
        JsonNode before = ok("GET", "/system/settings/email", null);
        // This suite targets a disposable DB; empty initial configuration cannot be restored via
        // this DTO.
        ok(
                "PUT",
                "/system/settings/email",
                Map.of(
                        "smtpHost",
                        "127.0.0.1",
                        "smtpPort",
                        1,
                        "fromEmail",
                        "e2e@example.com",
                        "fromName",
                        "E2E",
                        "encryption",
                        "NONE"));
        assertEquals(
                "127.0.0.1", ok("GET", "/system/settings/email", null).path("smtpHost").asText());
        rejected("PUT", "/system/settings/email", Map.of("smtpHost", ""), admin, 400);
        if (before.path("smtpHost").isTextual() && !before.path("smtpHost").asText().isBlank())
            ok("PUT", "/system/settings/email", before);
    }

    @Test
    void disabledSsoCanBeSavedByBothRoutes() throws Exception {
        for (String route : List.of("/auth-config/sso", "/system/settings/auth/sso")) {
            ok("PUT", route, Map.of("useSso", false, "ssoProtocolType", "OIDC"));
            assertFalse(ok("GET", "/system/settings/auth/sso", null).path("useSso").asBoolean());
            rejected("PUT", route, Map.of("useSso", true, "ssoProtocolType", "OIDC"), admin, 400);
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"wecom", "feishu", "dingtalk"})
    void disabledSocialLoginConfig(String kind) throws Exception {
        String field = kind + "Enabled";
        ok("PUT", "/auth-config/" + kind, Map.of(field, false));
        assertFalse(ok("GET", "/auth-config/" + kind, null).path(field).asBoolean());
    }

    @Test
    void invalidCredentialsAreRejectedBeforeAnyCloudCall() throws Exception {
        rejected(
                "PUT",
                "/system/settings/credentials",
                Map.of("accessKey", "", "accessSecret", ""),
                admin,
                400);
    }

    @ParameterizedTest
    @ValueSource(strings = {"ManagedAgent", "CustomAgent"})
    void scopedAgentSettingsRoundTrip(String type) throws Exception {
        String path = "/system/workspaces/" + ws + "/agent-settings?agentType=" + type;
        Map<String, Object> option =
                Map.of(
                        "id",
                        "network-e2e",
                        "name",
                        "E2E network",
                        "accessInternet",
                        true,
                        "accessVpc",
                        false);
        ok(
                "PUT",
                path,
                Map.of(
                        "networkOptions",
                        List.of(option),
                        "loggingOptions",
                        List.of(),
                        "ossMountOptions",
                        List.of(),
                        "agenticFsMountOptions",
                        List.of()));
        JsonNode data = ok("GET", path, null);
        assertEquals(ws, data.path("workspaceId").asText());
        assertEquals(type, data.path("agentType").asText());
        assertEquals("network-e2e", data.path("networkOptions").get(0).path("id").asText());
        assertTrue(
                ok("GET", "/system/workspaces/" + ws2 + "/agent-settings?agentType=" + type, null)
                        .path("networkOptions")
                        .isEmpty());
        ok(
                "PUT",
                path,
                Map.of(
                        "networkOptions",
                        List.of(),
                        "loggingOptions",
                        List.of(),
                        "ossMountOptions",
                        List.of(),
                        "agenticFsMountOptions",
                        List.of()));
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "GET /system/overview",
                "GET /system/version",
                "GET /system/announcements",
                "GET /system/settings/database",
                "GET /system/settings/email",
                "PUT /system/settings/email",
                "POST /system/settings/email/test",
                "GET /system/settings/credentials",
                "PUT /system/settings/credentials",
                "GET /system/settings/auth/registration",
                "PUT /system/settings/auth/registration",
                "GET /system/settings/auth/sso",
                "PUT /system/settings/auth/sso",
                "GET /auth-config",
                "PUT /auth-config/allow-registration",
                "PUT /auth-config/sso",
                "GET /system/workspaces/x/agent-settings?agentType=ManagedAgent",
                "PUT /system/workspaces/x/agent-settings?agentType=ManagedAgent"
            })
    void requiresAdmin(String route) throws Exception {
        String[] p = route.split(" ", 2);
        rejected(p[0], p[1], null, null, 401);
    }
}
