package com.funagent.e2e.resources;

import static org.junit.jupiter.api.Assertions.*;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

@Tag("cloud-write")
class ResourceLifecycleE2ETest extends CloudWriteTestBase {
    static Stream<ResourceScenarios.Resource> resources() { return ResourceScenarios.writable(); }

    @ParameterizedTest @MethodSource("resources")
    void createReadUpdateDeleteAndQuota(ResourceScenarios.Resource resource) throws Exception {
        JsonNode spec = fixture("resources", resource.route(), Map.of());
        ObjectNode create = spec.path("create").deepCopy();
        if (resource.type().equals("Model")) {
            // modelName identifies the provider's real model; isolate it in a new test-only connection.
            JsonNode connectionSpec = fixture("resources", "model-connections", Map.of());
            assertEquals(name, connectionSpec.path("create").path("name").asText());
            JsonNode connection = request("POST", "/model-connections", connectionSpec.get("create"));
            String connectionId = text(connection, "connectionId"), path = "/model-connections/" + query(connectionId);
            trackCreated("model-connections", "connectionId", connectionId, path);
            await(() -> request("GET", path, null), node -> matches(connectionSpec.path("readyStatuses"), node.path("status").asText()), "Create model dependency");
            create.put("connectionId", connectionId);
        } else {
            String nameField = resource.type().equals("MemoryStore") ? "memoryStoreName" : "name";
            assertEquals(name, create.path(nameField).asText(), "Creation fixture must use {{name}} for " + nameField);
        }
        long before = createdCount(resource.type());
        JsonNode result = request("POST", "/" + resource.route(), create);
        String id = text(result, resource.idField()), pathId = text(result, resource.pathField());
        String path = "/" + resource.route() + "/" + query(pathId);
        Created created = trackCreated(resource.route(), resource.idField(), id, path);
        JsonNode ready = await(() -> request("GET", path, null),
                node -> matches(spec.path("readyStatuses"), node.path("status").asText()),
                "Create " + resource.route());
        assertEquals(id, text(ready, resource.idField()));
        assertEquals(before + 1, createdCount(resource.type()));
        String other = developer(user(group()));
        rejected("GET", base(path), null, other, 403);
        rejected("GET", "/developer/workspaces/" + ws2 + path, null, auth, 403);
        request(resource.updateMethod(), path, spec.get("update"));
        var expected = spec.path("expectedAfterUpdate");
        assertTrue(expected.isObject() && !expected.isEmpty(), "expectedAfterUpdate requires JSON-pointer assertions");
        await(() -> request("GET", path, null), node -> {
            var fields = expected.fields();
            while (fields.hasNext()) { var entry = fields.next(); if (!entry.getValue().equals(node.at(entry.getKey()))) return false; }
            return true;
        }, "Update " + resource.route());
        assertEquals(before + 1, createdCount(resource.type()));
        deleteCreated(created);
        assertEquals(before, createdCount(resource.type()));
    }

    private boolean matches(JsonNode statuses, String actual) {
        assertTrue(statuses.isArray() && !statuses.isEmpty(), "readyStatuses must list documented platform states");
        for (JsonNode status : statuses) if (status.asText().equals(actual)) return true;
        return false;
    }
}
