package com.funagent.e2e.admin;

import static org.junit.jupiter.api.Assertions.*;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

@Tag("management")
class KnowledgeBaseAuthorizationE2ETest extends AdminApiTestBase {
    @ParameterizedTest
    @ValueSource(strings = {"user", "group"})
    void nativeKnowledgeBaseGrantsRoundTripWithinTheirWorkspace(String kind) throws Exception {
        String group = group();
        String principal = kind.equals("group") ? "/user-groups/" + group : "/manage/users/" + user(group);
        ok("PUT", principal + "/workspaces", Map.of("workspaces", List.of(workspace(ws, "SELECTED"), workspace(ws2, "SELECTED"))));
        ok("PUT", principal + "/resources", knowledgeBaseGrant("kb-local"));
        JsonNode result = ok("GET", principal + "/resources?workspaceId=" + ws, null);
        assertEquals("kb-local", result.path("effective").path("selectedResources").path("knowledgeBaseIds").get(0).asText());
        assertTrue(result.path("effective").path("selectedResources").path("mcpServerIds").isEmpty());
        assertTrue(ok("GET", principal + "/resources?workspaceId=" + ws2, null)
                .path("effective").path("selectedResources").path("knowledgeBaseIds").isEmpty());
        ok("PUT", principal + "/resources", Map.of("workspaceId", ws, "selectedResources", Map.of()));
        assertTrue(ok("GET", principal + "/resources?workspaceId=" + ws, null)
                .path("effective").path("selectedResources").path("knowledgeBaseIds").isEmpty());
    }

    @Test
    void inheritedNativeKnowledgeBaseGrantDoesNotConsumeCreationQuota() throws Exception {
        String group = group(), id = user(group), gp = "/user-groups/" + group, up = "/manage/users/" + id;
        grants(gp, ws, "SELECTED");
        ok("PUT", gp + "/resources", knowledgeBaseGrant("kb-inherited"));
        String quotaPath = "/workspaces/" + ws + "/quota";
        ok("PUT", gp + quotaPath, quota("KnowledgeBase", 3));
        JsonNode inherited = find(ok("GET", up + quotaPath, null).path("items"), "resourceType", "KnowledgeBase");
        assertEquals("USER_GROUP", inherited.path("source").asText());
        assertEquals(3, inherited.path("limit").asLong());
        assertEquals(0, inherited.path("used").asLong());
        JsonNode resources = ok("GET", up + "/resources?workspaceId=" + ws, null);
        assertEquals("kb-inherited", resources.path("effective").path("selectedResources").path("knowledgeBaseIds").get(0).asText());
        ok("PUT", up + quotaPath, quota("KnowledgeBase", 0));
        JsonNode own = find(okAs("GET", "/developer/workspaces/" + ws + "/quota", null, developer(id)).path("items"), "resourceType", "KnowledgeBase");
        assertEquals("USER", own.path("source").asText());
        assertEquals(0, own.path("limit").asLong());
        assertEquals(0, own.path("used").asLong());
        assertEquals(0, own.path("remaining").asLong());
    }

    private Map<String, Object> knowledgeBaseGrant(String id) {
        return Map.of("workspaceId", ws, "selectedResources", Map.of("knowledgeBaseIds", List.of(id)),
                "resourceDetails", List.of(Map.of("resourceType", "KnowledgeBase", "resourceId", id, "resourceName", "E2E knowledge base")));
    }
}
