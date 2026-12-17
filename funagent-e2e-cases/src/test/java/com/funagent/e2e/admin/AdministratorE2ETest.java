package com.funagent.e2e.admin;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.Map;

@Tag("management")
class AdministratorE2ETest extends AdminApiTestBase {
    @Test
    void initializedAdminIsQueryable() throws Exception {
        assertFalse(ok("GET", "/admins/need-init", null).asBoolean());
        assertEquals(config.adminUsername, ok("GET", "/admins", null).path("username").asText());
    }

    @Test
    void validatesInitializationBody() throws Exception {
        rejected("POST", "/admins/init", Map.of("username", "", "password", ""), null, 400);
    }

    @Test
    void invalidLogin() throws Exception {
        rejected(
                "POST",
                "/admins/login",
                Map.of("username", config.adminUsername, "password", "definitely-wrong"),
                null,
                400,
                401);
        rejected("POST", "/admins/login", Map.of("username", "", "password", ""), null, 400);
    }

    @Test
    void anonymousCannotReadAdministrator() throws Exception {
        legacyAdminDenied("GET", "/admins", null, null);
    }

    @Test
    void loginSupportsBearerAndSeparateCookie() throws Exception {
        Reply login =
                call(
                        "POST",
                        "/admins/login",
                        Map.of("username", config.adminUsername, "password", config.adminPassword),
                        null);
        success(login);
        String token = text(login.json().path("data"), "access_token");
        assertEquals(
                config.adminUsername,
                okAs("GET", "/admins", null, "Bearer " + token).path("username").asText());
        assertTrue(
                login.cookies().stream()
                        .anyMatch(
                                c -> c.startsWith("auth_token_admin=") && c.contains("HttpOnly")));
    }

    @Test
    void logoutRevokesSession() throws Exception {
        String disposable =
                login(
                        "/admins/login",
                        Map.of("username", config.adminUsername, "password", config.adminPassword),
                        "auth_token_admin");
        try {
            Reply logout = call("POST", "/admins/logout", null, disposable);
            assertEquals(200, logout.status());
            assertTrue(
                    logout.cookies().stream()
                            .anyMatch(
                                    c ->
                                            c.startsWith("auth_token_admin=")
                                                    && c.contains("Max-Age=0")));
            legacyAdminDenied("GET", "/admins", null, disposable);
        } finally {
            // Legacy tokens have second precision and no jti. A new login in this same
            // second may produce the revoked token; don't leak that timing into other tests.
            Thread.sleep(1100);
        }
    }

    @Test
    void passwordValidationAndRestore() throws Exception {
        assertTrue(
                config.adminPassword.matches(
                        "(?s)(?=.*[A-Za-z])(?=.*[0-9])(?=.*[!@#$%^&*()_+\\-=]).{8,}"),
                "Dedicated test admin needs a strong password to restore through the password API");
        rejected("PATCH", "/admins/password", Map.of("newPassword", "weak"), admin, 400);
        try {
            ok("PATCH", "/admins/password", Map.of("newPassword", password));
            String changed =
                    login(
                            "/admins/login",
                            Map.of("username", config.adminUsername, "password", password),
                            "auth_token_admin");
            okAs("PATCH", "/admins/password", Map.of("newPassword", config.adminPassword), changed);
        } finally {
            // The dedicated test admin must use a strong password so the same API can restore it.
            String changed = loginWithEitherPassword();
            okAs("PATCH", "/admins/password", Map.of("newPassword", config.adminPassword), changed);
        }
    }

    private String loginWithEitherPassword() throws Exception {
        Reply original =
                call(
                        "POST",
                        "/admins/login",
                        Map.of("username", config.adminUsername, "password", config.adminPassword),
                        null);
        String candidate = original.status() == 200 ? config.adminPassword : password;
        return login(
                "/admins/login",
                Map.of("username", config.adminUsername, "password", candidate),
                "auth_token_admin");
    }
}
