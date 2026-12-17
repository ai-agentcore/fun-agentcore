package com.funagent.e2e.admin;

import static org.junit.jupiter.api.Assertions.*;

import com.fasterxml.jackson.databind.JsonNode;

import org.junit.jupiter.api.*;

import java.util.*;

@Tag("management")
class CreationAuthorizationE2ETest extends AdminApiTestBase {
    private Map<String, Object> initialAccess() {
        return Map.of(
                "workspaces",
                List.of(workspace(ws, "SELECTED")),
                "resources",
                List.of(resourceGrant(ws, "agent-initial")),
                "quotas",
                List.of(
                        Map.of(
                                "workspaceId",
                                ws,
                                "items",
                                List.of(Map.of("resourceType", "ManagedAgent", "limit", 3)))));
    }

    @Test
    void createUserWithInitialAuthorizationAndQuota() throws Exception {
        String id = createUser(group(), initialAccess());
        assertInitialAccess("/manage/users/" + id);
    }

    @Test
    void createGroupWithInitialAuthorizationAndQuota() throws Exception {
        Map<String, Object> body = new LinkedHashMap<>(initialAccess());
        body.put("name", "e2e-initial-" + suffix);
        String id = text(ok("POST", "/user-groups", body), "id");
        track("/user-groups/" + id);
        assertInitialAccess("/user-groups/" + id);
        String user = user(id);
        assertEquals(
                "USER_GROUP",
                find(
                                ok(
                                                "GET",
                                                "/manage/users/"
                                                        + user
                                                        + "/workspaces/"
                                                        + ws
                                                        + "/quota",
                                                null)
                                        .path("items"),
                                "resourceType",
                                "ManagedAgent")
                        .path("source")
                        .asText());
    }

    @Test
    void invalidInitialAuthorizationRollsBackUserCreation() throws Exception {
        String group = group(), name = "e2e-rollback-" + suffix;
        rejected(
                "POST",
                "/manage/users",
                Map.of(
                        "username",
                        name,
                        "email",
                        name + "@example.com",
                        "userGroupId",
                        group,
                        "resources",
                        List.of(resourceGrant(ws, "agent-invalid"))),
                admin,
                400);
        rejected("GET", "/manage/users/lookup/by-username?username=" + name, null, admin, 404);
    }

    private void assertInitialAccess(String base) throws Exception {
        find(ok("GET", base + "/workspaces", null), "workspaceId", ws);
        JsonNode resources = ok("GET", base + "/resources?workspaceId=" + ws, null);
        assertEquals(
                "agent-initial",
                resources
                        .path("effective")
                        .path("selectedResources")
                        .path("managedAgentIds")
                        .get(0)
                        .asText());
        assertEquals(
                3,
                find(
                                ok("GET", base + "/workspaces/" + ws + "/quota", null)
                                        .path("items"),
                                "resourceType",
                                "ManagedAgent")
                        .path("limit")
                        .asInt());
    }
}
