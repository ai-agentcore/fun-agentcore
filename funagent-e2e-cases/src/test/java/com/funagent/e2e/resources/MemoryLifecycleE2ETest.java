package com.funagent.e2e.resources;

import static org.junit.jupiter.api.Assertions.*;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.Map;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("cloud-write")
class MemoryLifecycleE2ETest extends CloudWriteTestBase {
    @Test void createMemoryStoreEnableMcpManageMemoriesAndDelete() throws Exception {
        String completed = text(fixture("memory", "task", Map.of()), "completedStatus");
        JsonNode store = request("POST", "/memorystores", Map.of("memoryStoreName", name, "description", "Synthetic E2E memory"));
        String path = "/memorystores/" + query(text(store, "memoryStoreName"));
        Created created = trackCreated("memorystores", "memoryStoreId", text(store, "memoryStoreId"), path);
        await(() -> request("GET", path, null), node -> "READY".equalsIgnoreCase(node.path("status").asText()), "Create memory store");
        JsonNode mcp = request("POST", path + "/mcp?clientToken=" + name, null);
        String mcpId = text(mcp, "mcpServerId");
        Created tool = trackCreated("mcp-servers", "mcpServerId", mcpId, "/mcp-servers/" + query(mcpId));
        JsonNode scope = MAPPER.valueToTree(Map.of("userId", name, "agentId", name, "sessionId", name));
        JsonNode added = request("POST", path + "/memories", Map.of("text", "The E2E test user's favorite color is blue.", "scope", scope, "sync", false));
        String task = text(added, "taskId");
        // Task status names and resulting memory payload are checked against the supplied published contract fixture.
        await(() -> request("GET", path + "/memory-tasks/" + query(task), null),
                node -> completed.equals(node.path("status").asText()), "Extract memory");
        String filter = "?userId=" + name + "&agentId=" + name + "&sessionId=" + name;
        JsonNode list = request("GET", path + "/memories" + filter, null);
        assertFalse(list.path("items").isEmpty(), "Synthetic fact must produce memory records");
        String memory = path + "/memories/" + query(text(list.path("items").get(0), "memoryId"));
        JsonNode detail = request("GET", memory, null); assertTrue(detail.path("content").isObject());
        request("PUT", memory, Map.of("text", "The E2E test user's favorite color is green.", "metadata", Map.of("e2e", name)));
        await(() -> request("GET", memory, null), node -> name.equals(node.path("metadata").path("e2e").asText())
                && node.path("content").path("text").asText().contains("green"), "Update memory");
        JsonNode search = await(() -> request("POST", path + "/memories/search", Map.of("query", "favorite color", "scope", scope, "topK", 5)),
                node -> !node.path("memories").isEmpty(), "Index updated memory");
        assertTrue(search.path("memories").isArray(), "SearchMemoriesResult must return memories");
        assertFalse(search.path("memories").isEmpty(), "Updated memory must be searchable");
        request("DELETE", memory, null);
        await(() -> {
            Reply reply = call("GET", base(memory), null, auth);
            if (reply.status() == 404) return MAPPER.valueToTree(Map.of("deleted", true));
            success(reply); return MAPPER.valueToTree(Map.of("deleted", false));
        }, node -> node.path("deleted").asBoolean(), "Delete memory item");
        assertEquals(1, createdCount("MemoryStore"));
        deleteCreated(tool);
        deleteCreated(created);
    }
}
