package com.funagent.e2e.admin;

import static org.junit.jupiter.api.Assertions.*;

import com.fasterxml.jackson.databind.JsonNode;

import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.*;

@Tag("management")
class WorkspaceAuthorizationE2ETest extends AdminApiTestBase {
    @ParameterizedTest
    @ValueSource(strings = {"user", "group"})
    void replaceWorkspaceGrantsAndOptionalNames(String kind) throws Exception {
        String group = group();
        String base =
                kind.equals("group") ? "/user-groups/" + group : "/manage/users/" + user(group);
        grants(base, ws, "SELECTED");
        JsonNode item = find(ok("GET", base + "/workspaces", null), "workspaceId", ws);
        assertEquals(ws, item.path("workspaceName").asText());
        assertEquals("SELECTED", item.path("direct").path("accessMode").asText());
        ok(
                "PUT",
                base + "/workspaces",
                Map.of(
                        "workspaces",
                        List.of(
                                Map.of(
                                        "workspaceId",
                                        ws,
                                        "workspaceName",
                                        "Test workspace",
                                        "accessMode",
                                        "ALL"))));
        grants(base, ws, "SELECTED");
        assertEquals(
                "Test workspace",
                find(ok("GET", base + "/workspaces", null), "workspaceId", ws)
                        .path("workspaceName")
                        .asText());
        ok("PUT", base + "/workspaces", Map.of("workspaces", List.of()));
        assertTrue(ok("GET", base + "/workspaces", null).isEmpty());
    }

    @Test
    void inheritedAndDirectModesAreCombined() throws Exception {
        String group = group(), id = user(group), base = "/manage/users/" + id;
        grants("/user-groups/" + group, ws, "ALL");
        grants(base, ws, "SELECTED");
        JsonNode item = find(ok("GET", base + "/workspaces", null), "workspaceId", ws);
        assertEquals("SELECTED", item.path("direct").path("accessMode").asText());
        assertEquals(group, item.path("inherited").get(0).path("userGroupId").asText());
        assertEquals("ALL", item.path("effective").path("accessMode").asText());
        ok("PUT", base + "/workspaces", Map.of("workspaces", List.of()));
        item = find(ok("GET", base + "/workspaces", null), "workspaceId", ws);
        assertTrue(item.path("direct").isNull());
        assertEquals("ALL", item.path("effective").path("accessMode").asText());
        find(okAs("GET", "/developer/workspaces", null, developer(id)), "workspaceId", ws);
    }

    @ParameterizedTest
    @ValueSource(strings = {"user", "group"})
    void selectedResourceRoundTripAndWorkspaceIsolation(String kind) throws Exception {
        String group = group();
        String base =
                kind.equals("group") ? "/user-groups/" + group : "/manage/users/" + user(group);
        Map<String, Object> grant = resourceGrant(ws, "agent-e2e");
        rejected("PUT", base + "/resources", grant, admin, 400);
        ok(
                "PUT",
                base + "/workspaces",
                Map.of(
                        "workspaces",
                        List.of(workspace(ws, "SELECTED"), workspace(ws2, "SELECTED"))));
        ok("PUT", base + "/resources", grant);
        JsonNode result = ok("GET", base + "/resources?workspaceId=" + ws, null);
        assertEquals(
                "agent-e2e",
                result.path("effective")
                        .path("selectedResources")
                        .path("managedAgentIds")
                        .get(0)
                        .asText());
        assertTrue(
                ok("GET", base + "/resources?workspaceId=" + ws2, null)
                        .path("effective")
                        .path("selectedResources")
                        .path("managedAgentIds")
                        .isEmpty());
        ok("PUT", base + "/resources", Map.of("workspaceId", ws, "selectedResources", Map.of()));
        assertTrue(
                ok("GET", base + "/resources?workspaceId=" + ws, null)
                        .path("effective")
                        .path("selectedResources")
                        .path("managedAgentIds")
                        .isEmpty());
        grants(base, ws, "ALL");
        rejected("PUT", base + "/resources", grant, admin, 400);
    }

    @Test
    void directResourcesUnionWithInheritedResources() throws Exception {
        String group = group(), id = user(group), base = "/manage/users/" + id;
        grants("/user-groups/" + group, ws, "SELECTED");
        grants(base, ws, "SELECTED");
        ok("PUT", "/user-groups/" + group + "/resources", resourceGrant(ws, "agent-group"));
        ok("PUT", base + "/resources", resourceGrant(ws, "agent-user"));
        JsonNode result = ok("GET", base + "/resources?workspaceId=" + ws, null);
        assertEquals(
                1, result.path("direct").path("selectedResources").path("managedAgentIds").size());
        assertEquals(1, result.path("inherited").size());
        assertEquals(
                2,
                result.path("effective").path("selectedResources").path("managedAgentIds").size());
    }

    @Test
    void validatesWorkspaceAndResourceMetadata() throws Exception {
        String base = "/user-groups/" + group();
        rejected(
                "PUT",
                base + "/workspaces",
                Map.of("workspaces", List.of(workspace(ws, "INVALID"))),
                admin,
                400);
        rejected(
                "PUT",
                base + "/workspaces",
                Map.of("workspaces", List.of(workspace(ws, "ALL"), workspace(ws, "SELECTED"))),
                admin,
                400);
        grants(base, ws, "SELECTED");
        rejected(
                "PUT",
                base + "/resources",
                Map.of(
                        "workspaceId",
                        ws,
                        "selectedResources",
                        Map.of("managedAgentIds", List.of("new-agent"))),
                admin,
                400);
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "GET /manage/users/missing/workspaces",
                "PUT /manage/users/missing/workspaces",
                "GET /manage/users/missing/resources?workspaceId=x",
                "PUT /manage/users/missing/resources",
                "GET /user-groups/missing/workspaces",
                "PUT /user-groups/missing/workspaces",
                "GET /user-groups/missing/resources?workspaceId=x",
                "PUT /user-groups/missing/resources"
            })
    void requiresAdmin(String route) throws Exception {
        String[] p = route.split(" ", 2);
        rejected(p[0], p[1], null, null, 401);
    }
}
