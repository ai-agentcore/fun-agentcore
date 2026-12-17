package com.funagent.e2e.resources;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

import com.funagent.e2e.admin.AdminApiTestBase;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

@Tag("cloud")
class ResourceDetailE2ETest extends AdminApiTestBase {
    @BeforeEach void requireWorkspace() {
        assumeFalse(config.cloudWorkspaceId.isBlank(), "Set FUNAGENT_E2E_WORKSPACE_ID for actual resource detail reads");
    }

    static Stream<ResourceScenarios.Resource> resources() {
        return Stream.concat(ResourceScenarios.writable(), Stream.of(
                new ResourceScenarios.Resource("knowledge-bases", "KnowledgeBase", "knowledgeBaseId", "knowledgeBaseId", "PATCH"),
                new ResourceScenarios.Resource("skills", "Skill", "name", "name", ""),
                new ResourceScenarios.Resource("service-endpoints", "ServiceEndpoint", "serviceEndpointId", "serviceEndpointId", "")));
    }

    @ParameterizedTest @MethodSource("resources")
    void detailsHaveOwnDtoAndEnforceResourceGrant(ResourceScenarios.Resource resource) throws Exception {
        String workspace = config.cloudWorkspaceId;
        var page = ok("GET", "/manage/resources/workspaces/" + query(workspace) + "/" + resource.route()
                + ResourceRoutes.pageQuery(resource.route(), true), null);
        var items = page.path(resource.route().equals("skills") ? "pageItems" : "items");
        assertTrue(items.isArray());
        assumeFalse(items.isEmpty(), "No existing " + resource.route() + "; detail read not executed");
        var item = items.get(0);
        String path = "/developer/workspaces/" + query(workspace) + "/" + resource.route() + "/" + query(text(item, resource.pathField()));
        String id = user(group()); grants("/manage/users/" + id, workspace, "ALL");
        var detail = okAs("GET", path, null, developer(id));
        assertEquals(text(item, resource.idField()), text(detail, resource.idField()));
        assertFalse(detail.has("data"), "Do not return a nested SDK envelope");
        grants("/manage/users/" + id, workspace, "SELECTED");
        rejected("GET", path, null, developer(id), 403);
    }
}
