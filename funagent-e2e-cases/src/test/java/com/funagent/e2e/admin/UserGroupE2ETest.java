package com.funagent.e2e.admin;

import static org.junit.jupiter.api.Assertions.*;

import com.fasterxml.jackson.databind.JsonNode;

import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.Map;
import java.util.stream.Stream;

@Tag("management")
class UserGroupE2ETest extends AdminApiTestBase {
    @Test
    void createLookupListUpdateAndDelete() throws Exception {
        String id = group();
        String path = "/user-groups/" + id;
        JsonNode detail = ok("GET", path, null);
        String name = text(detail, "name");
        assertEquals(
                id,
                ok("GET", "/user-groups/lookup/by-name?name=" + query(name), null)
                        .path("id")
                        .asText());
        JsonNode page =
                ok("GET", "/user-groups?pageNumber=1&pageSize=10&name=" + query(name), null);
        assertEquals(1, page.path("total").asInt());
        find(page.path("items"), "id", id);
        String renamed = "renamed-" + suffix;
        ok("PUT", path + "/basic", Map.of("name", renamed, "description", "changed"));
        assertEquals(renamed, ok("GET", path, null).path("name").asText());
        ok("DELETE", path, null);
        rejected("GET", path, null, admin, 404);
    }

    @Test
    void rejectsEmptyNameAndDuplicateName() throws Exception {
        rejected("POST", "/user-groups", Map.of("name", ""), admin, 400);
        String id = group();
        String name = text(ok("GET", "/user-groups/" + id, null), "name");
        rejected("POST", "/user-groups", Map.of("name", name), admin, 409);
    }

    static Stream<String> protectedRoutes() {
        return Stream.of(
                "GET /user-groups",
                "POST /user-groups",
                "GET /user-groups/missing",
                "PUT /user-groups/missing/basic",
                "DELETE /user-groups/missing");
    }

    @ParameterizedTest
    @MethodSource("protectedRoutes")
    void requiresAdmin(String route) throws Exception {
        String[] parts = route.split(" ", 2);
        rejected(parts[0], parts[1], null, null, 401);
    }
}
