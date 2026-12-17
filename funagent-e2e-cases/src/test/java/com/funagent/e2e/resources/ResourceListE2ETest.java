package com.funagent.e2e.resources;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

import com.fasterxml.jackson.databind.JsonNode;
import com.funagent.e2e.admin.AdminApiTestBase;

import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

/** Cloud operations are GET only. Writes create/remove local FunAgent test users and grants. */
@Tag("cloud")
class ResourceListE2ETest extends AdminApiTestBase {
    @BeforeEach
    void requireWorkspace() {
        assumeFalse(
                config.cloudWorkspaceId.isBlank(),
                "Set FUNAGENT_E2E_WORKSPACE_ID; cloud list cases were not executed");
    }

    static Stream<String> resources() {
        return ResourceRoutes.catalogs();
    }

    @ParameterizedTest
    @MethodSource("resources")
    void adminListsCatalog(String resource) throws Exception {
        String path = "/manage/resources/workspaces/" + config.cloudWorkspaceId + "/" + resource;
        JsonNode page = ok("GET", path + ResourceRoutes.pageQuery(resource, true), null);
        assertPage(page, resource, true);
        assertNextPage(path, resource, page, admin);
    }

    @ParameterizedTest
    @MethodSource("resources")
    void authorizedUserListsCatalog(String resource) throws Exception {
        String id = user(group());
        grants("/manage/users/" + id, config.cloudWorkspaceId, "ALL");
        String auth = developer(id),
                path = "/developer/workspaces/" + config.cloudWorkspaceId + "/" + resource;
        JsonNode page = okAs("GET", path + ResourceRoutes.pageQuery(resource, false), null, auth);
        assertPage(page, resource, false);
        assertNextPage(path, resource, page, auth);
    }

    @Test
    void adminWorkspaceCatalogAndOverview() throws Exception {
        JsonNode page = ok("GET", "/manage/resources/workspaces?maxResults=10", null);
        assertTrue(page.path("items").isArray());
        JsonNode overview = ok("GET", "/system/overview", null);
        for (String name :
                new String[] {
                    "totalUsers",
                    "activeUsers",
                    "totalUserGroups",
                    "totalWorkspaces",
                    "enabledWorkspaces"
                })
            assertTrue(
                    overview.path(name).isIntegralNumber() && overview.path(name).asLong() >= 0,
                    "Missing statistic " + name);
    }

    @Test
    void selectedUserSeesNoUnassignedAgents() throws Exception {
        String id = user(group());
        grants("/manage/users/" + id, config.cloudWorkspaceId, "SELECTED");
        JsonNode page =
                okAs(
                        "GET",
                        "/developer/workspaces/" + config.cloudWorkspaceId + "/agents",
                        null,
                        developer(id));
        assertTrue(page.path("items").isArray());
        assertEquals(0, page.path("items").size());
    }

    private void assertPage(JsonNode page, String resource, boolean admin) {
        String itemsField = resource.equals("skills") ? "pageItems" : "items";
        assertTrue(
                page.path(itemsField).isArray(),
                "List must return " + itemsField + "; empty lists are valid");
        assertFalse(page.has("data"), "Resource DTO must not nest SDK data again");
        if (resource.equals("agents")) {
            String total = admin ? "total" : "totalCount";
            assertTrue(page.path(total).isIntegralNumber());
            assertTrue(page.path(total).asLong() >= page.path(itemsField).size());
        }
        if (resource.equals("service-endpoints"))
            for (JsonNode item : page.path(itemsField))
                assertTrue(
                        item.path("apiKey").isMissingNode() || item.path("apiKey").isNull(),
                        "Endpoint list must not include an API key");
    }

    private void assertNextPage(String path, String resource, JsonNode first, String auth)
            throws Exception {
        String token = first.path("nextToken").asText("");
        if (!token.isBlank()) {
            JsonNode next =
                    okAs("GET", path + "?maxResults=10&nextToken=" + query(token), null, auth);
            assertTrue(next.path("items").isArray());
            assertNotEquals(
                    token, next.path("nextToken").asText(""), "List pagination must advance");
        }
        if (resource.equals("skills") && first.path("pagesAvailable").asInt() > 1)
            assertTrue(
                    okAs("GET", path + "?pageNo=2&pageSize=10", null, auth)
                            .path("pageItems")
                            .isArray());
    }
}
