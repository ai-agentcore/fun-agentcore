package com.funagent.e2e.admin;

import static org.junit.jupiter.api.Assertions.*;

import com.fasterxml.jackson.databind.JsonNode;

import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.*;

@Tag("management")
class QuotaE2ETest extends AdminApiTestBase {
    @Test
    void systemGroupUserPrecedenceAndWorkspaceIsolation() throws Exception {
        String group = group(),
                id = user(group),
                gp = "/user-groups/" + group,
                up = "/manage/users/" + id;
        ok(
                "PUT",
                gp + "/workspaces",
                Map.of(
                        "workspaces",
                        List.of(workspace(ws, "SELECTED"), workspace(ws2, "SELECTED"))));
        String q = up + "/workspaces/" + ws + "/quota", gq = gp + "/workspaces/" + ws + "/quota";
        JsonNode initial = find(ok("GET", q, null).path("items"), "resourceType", "ManagedAgent");
        assertEquals("SYSTEM", initial.path("source").asText());
        ok("PUT", gq, quota("ManagedAgent", 7));
        JsonNode inherited = find(ok("GET", q, null).path("items"), "resourceType", "ManagedAgent");
        assertEquals(7, inherited.path("limit").asInt());
        assertEquals("USER_GROUP", inherited.path("source").asText());
        JsonNode direct =
                find(
                        ok("PUT", q, quota("ManagedAgent", 2)).path("items"),
                        "resourceType",
                        "ManagedAgent");
        assertEquals(2, direct.path("limit").asInt());
        assertEquals("USER", direct.path("source").asText());
        assertEquals(0, direct.path("used").asInt());
        assertEquals(2, direct.path("remaining").asInt());
        JsonNode other =
                find(
                        ok("GET", up + "/workspaces/" + ws2 + "/quota", null).path("items"),
                        "resourceType",
                        "ManagedAgent");
        assertEquals("SYSTEM", other.path("source").asText());
        ok("PUT", q, Map.of("items", List.of()));
        assertEquals(
                7,
                find(ok("GET", q, null).path("items"), "resourceType", "ManagedAgent")
                        .path("limit")
                        .asInt());
        ok("PUT", gq, Map.of("items", List.of()));
        assertEquals(
                "SYSTEM",
                find(ok("GET", q, null).path("items"), "resourceType", "ManagedAgent")
                        .path("source")
                        .asText());
    }

    @Test
    void assignedResourcesDoNotConsumeCreationQuota() throws Exception {
        String id = user(group()), base = "/manage/users/" + id;
        grants(base, ws, "SELECTED");
        ok("PUT", base + "/resources", resourceGrant(ws, "assigned-agent"));
        String q = base + "/workspaces/" + ws + "/quota";
        for (long limit : new long[] {0, -1}) {
            JsonNode item =
                    find(
                            ok("PUT", q, quota("ManagedAgent", limit)).path("items"),
                            "resourceType",
                            "ManagedAgent");
            assertEquals(0, item.path("used").asLong());
            assertEquals(limit, item.path("remaining").asLong());
        }
        JsonNode own = okAs("GET", "/developer/workspaces/" + ws + "/quota", null, developer(id));
        assertEquals(id, own.path("userId").asText());
    }

    @Test
    void allResourceCategoriesAreRepresented() throws Exception {
        Set<String> expected =
                Set.of(
                        "ManagedAgent",
                        "CustomAgent",
                        "ExternalAgent",
                        "ModelConnection",
                        "Model",
                        "Credential",
                        "Mcp",
                        "KnowledgeBase",
                        "MemoryStore",
                        "ServiceEndpoint",
                        "Skill");
        Set<String> actual = new HashSet<>();
        ok("GET", "/system/settings/resource-quota-defaults", null)
                .path("items")
                .forEach(item -> actual.add(item.path("resourceType").asText()));
        assertEquals(expected, actual);
    }

    @Test
    void systemDefaultsCanBePatchedAndRestored() throws Exception {
        String path = "/system/settings/resource-quota-defaults";
        JsonNode before = ok("GET", path, null);
        try {
            JsonNode updated = ok("PATCH", path, quota("Skill", 9));
            assertEquals(
                    9, find(updated.path("items"), "resourceType", "Skill").path("limit").asInt());
        } finally {
            ok("PATCH", path, before);
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"user", "group"})
    void rejectsInvalidQuota(String kind) throws Exception {
        String group = group();
        String base =
                kind.equals("user") ? "/manage/users/" + user(group) : "/user-groups/" + group;
        String path = base + "/workspaces/" + ws + "/quota";
        rejected("PUT", path, quota("Skill", 1), admin, 400);
        grants(base, ws, "ALL");
        rejected("PUT", path, quota("Skill", -2), admin, 400);
        rejected("PUT", path, quota("obsolete-quota-type", 1), admin, 400);
        rejected(
                "PUT",
                path,
                Map.of(
                        "items",
                        List.of(
                                Map.of("resourceType", "Skill", "limit", 1),
                                Map.of("resourceType", "Skill", "limit", 2))),
                admin,
                400);
    }

    @Test
    void ordinaryUserCannotChangeQuotas() throws Exception {
        String group = group(), id = user(group);
        grants("/manage/users/" + id, ws, "ALL");
        String dev = developer(id);
        rejected(
                "PUT",
                "/manage/users/" + id + "/workspaces/" + ws + "/quota",
                quota("Skill", 99),
                dev,
                401,
                403);
        rejected(
                "PATCH",
                "/system/settings/resource-quota-defaults",
                quota("Skill", 99),
                dev,
                401,
                403);
        rejected("GET", "/developer/workspaces/" + ws2 + "/quota", null, dev, 403);
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "GET /system/settings/resource-quota-defaults",
                "PATCH /system/settings/resource-quota-defaults",
                "GET /manage/users/missing/workspaces/x/quota",
                "PUT /manage/users/missing/workspaces/x/quota",
                "GET /user-groups/missing/workspaces/x/quota",
                "PUT /user-groups/missing/workspaces/x/quota"
            })
    void requiresAdmin(String route) throws Exception {
        String[] p = route.split(" ", 2);
        rejected(p[0], p[1], null, null, 401);
    }
}
