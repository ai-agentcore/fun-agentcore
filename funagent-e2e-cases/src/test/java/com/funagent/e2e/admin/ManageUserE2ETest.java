package com.funagent.e2e.admin;

import static org.junit.jupiter.api.Assertions.*;

import com.fasterxml.jackson.databind.JsonNode;

import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.*;

@Tag("management")
class ManageUserE2ETest extends AdminApiTestBase {
    @Test
    void createLookupListUpdateAndDelete() throws Exception {
        String id = user(group());
        String path = "/manage/users/" + id;
        JsonNode detail = ok("GET", path, null);
        String name = text(detail, "username");
        assertEquals(
                id,
                ok("GET", "/manage/users/lookup/by-username?username=" + query(name), null)
                        .path("id")
                        .asText());
        JsonNode page =
                ok("GET", "/manage/users?pageNumber=1&pageSize=10&username=" + query(name), null);
        assertEquals(1, page.path("total").asInt());
        find(page.path("items"), "id", id);
        String otherGroup = group(); // Delete the user before either of its groups.
        ok(
                "PATCH",
                path + "/basic",
                Map.of("username", "renamed-" + suffix, "userGroupId", otherGroup));
        assertEquals(otherGroup, ok("GET", path, null).path("userGroupId").asText());
        ok("DELETE", path, null);
        rejected("GET", path, null, admin, 404);
    }

    @Test
    void disableAndEnableChangesLogin() throws Exception {
        String id = user(group());
        String email = text(ok("GET", "/manage/users/" + id, null), "email");
        developer(id);
        ok("POST", "/manage/users/" + id + "/disable", null);
        rejected(
                "POST",
                "/developer/login",
                Map.of("email", email, "password", password),
                null,
                401);
        ok("POST", "/manage/users/" + id + "/enable", null);
        developer(id);
    }

    @Test
    void validatesRequiredGroupAndEmail() throws Exception {
        rejected(
                "POST",
                "/manage/users",
                Map.of("username", "invalid-" + suffix, "email", "bad"),
                admin,
                400);
        rejected(
                "POST",
                "/manage/users",
                Map.of(
                        "username",
                        "invalid-" + suffix,
                        "email",
                        "test@example.com",
                        "userGroupId",
                        "missing"),
                admin,
                400,
                404);
    }

    @Test
    void batchCreatesOwnFixtures() throws Exception {
        String group = group();
        List<Map<String, Object>> users = new ArrayList<>();
        for (int i = 0; i < 2; i++)
            users.add(
                    Map.of(
                            "username",
                            "batch-" + suffix + i,
                            "email",
                            "batch-" + suffix + i + "@example.com",
                            "userGroupId",
                            group,
                            "initialPassword",
                            password));
        JsonNode result = ok("POST", "/manage/users/batch", Map.of("users", users));
        // Register all created rows before asserting the aggregate result, so partial failures are
        // cleaned.
        for (Map<String, Object> item : users) {
            JsonNode found =
                    ok(
                            "GET",
                            "/manage/users/lookup/by-username?username="
                                    + query(item.get("username").toString()),
                            null);
            track("/manage/users/" + text(found, "id"));
        }
        assertEquals(2, result.path("successCount").asInt());
        assertEquals(0, result.path("failedUsers").size());
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "GET /manage/users",
                "POST /manage/users",
                "POST /manage/users/batch",
                "GET /manage/users/missing",
                "PATCH /manage/users/missing/basic",
                "POST /manage/users/missing/disable",
                "POST /manage/users/missing/enable",
                "DELETE /manage/users/missing"
            })
    void requiresAdmin(String route) throws Exception {
        String[] p = route.split(" ", 2);
        rejected(p[0], p[1], null, null, 401);
    }
}
