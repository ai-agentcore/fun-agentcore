package com.funagent.e2e.resources;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

import com.fasterxml.jackson.databind.JsonNode;
import com.funagent.e2e.admin.AdminApiTestBase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Cloud reads only. An existing native knowledge base is needed for nested list cases. */
@Tag("cloud")
class KnowledgeBaseListE2ETest extends AdminApiTestBase {
    @BeforeEach
    void requireWorkspace() {
        assumeFalse(config.cloudWorkspaceId.isBlank(), "Set FUNAGENT_E2E_WORKSPACE_ID; native knowledge base reads were not executed");
    }

    @ParameterizedTest
    @ValueSource(strings = {"assets", "chunks", "sources"})
    void authorizedUserListsNativeKnowledgeBaseContentsAndNextPage(String resource) throws Exception {
        JsonNode bases = ok("GET", "/manage/resources/workspaces/" + config.cloudWorkspaceId + "/knowledge-bases?maxResults=1", null);
        assumeFalse(bases.path("items").isEmpty(), "An existing native knowledge base is required for " + resource + "; no cloud resource was created");
        String kb = text(bases.path("items").get(0), "knowledgeBaseId");
        String id = user(group());
        grants("/manage/users/" + id, config.cloudWorkspaceId, "ALL");
        String auth = developer(id);
        String path = "/developer/workspaces/" + config.cloudWorkspaceId + "/knowledge-bases/" + query(kb) + "/" + resource;
        JsonNode page = okAs("GET", path + "?maxResults=1", null, auth);
        assertTrue(page.path("items").isArray());
        assertFalse(page.has("data"), "FunAgent DTO must not contain another SDK envelope");
        for (JsonNode item : page.path("items")) {
            if (resource.equals("assets")) text(item, "assetId");
            if (resource.equals("chunks")) {
                text(item, "assetId");
                assertTrue(item.path("chunkSeq").asInt() >= 1);
            }
            if (resource.equals("sources")) text(item, "eventStreamingName");
        }
        String token = page.path("nextToken").asText("");
        if (!token.isBlank()) {
            JsonNode next = okAs("GET", path + "?maxResults=1&nextToken=" + query(token), null, auth);
            assertTrue(next.path("items").isArray());
            assertNotEquals(token, next.path("nextToken").asText(""), "Cursor must advance");
        }
    }

    @Test
    void selectedUserCannotSeeUnassignedNativeKnowledgeBasesOrTheirTotal() throws Exception {
        String id = user(group());
        grants("/manage/users/" + id, config.cloudWorkspaceId, "SELECTED");
        JsonNode page = okAs("GET", "/developer/workspaces/" + config.cloudWorkspaceId + "/knowledge-bases?maxResults=1", null, developer(id));
        assertTrue(page.path("items").isArray());
        assertTrue(page.path("items").isEmpty());
        assertFalse(page.hasNonNull("totalCount"));
    }
}
