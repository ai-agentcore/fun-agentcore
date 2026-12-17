package com.funagent.e2e.resources;

import static org.junit.jupiter.api.Assertions.*;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.Map;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

@Tag("cloud-write")
class KnowledgeBaseSourceLifecycleE2ETest extends CloudWriteTestBase {
    @ParameterizedTest @ValueSource(strings = {"oss", "feishu"})
    void createReadUpdateStartPauseDeleteSource(String type) throws Exception {
        JsonNode created = request("POST", "/knowledge-bases?clientToken=" + name, Map.of("name", name));
        String kbId = text(created, "knowledgeBaseId"), kb = "/knowledge-bases/" + query(kbId);
        trackCreated("knowledge-bases", "knowledgeBaseId", kbId, kb);
        await(() -> request("GET", kb, null), node -> "Active".equals(node.path("status").asText()), "Create source knowledge base");
        JsonNode spec = fixture("sources", type, Map.of("knowledgeBaseId", kbId));
        ObjectNode body = spec.path("create").deepCopy(); body.put("eventStreamingName", name);
        request("POST", kb + "/sources", body);
        String source = kb + "/sources/" + query(name);
        boolean[] deletion = {false, false};
        Action remove = () -> {
            if (deletion[1]) return;
            if (!deletion[0]) { request("DELETE", source, null); deletion[0] = true; }
            await(() -> request("GET", kb + "/sources?namePrefix=" + name, null), node -> node.path("items").isArray()
                    && node.path("items").isEmpty(), "Delete source");
            deletion[1] = true;
        };
        cleanup("Source " + name, remove);
        assertEquals(name, text(request("GET", source, null), "eventStreamingName"));
        find(request("GET", kb + "/sources?maxResults=1&namePrefix=" + name, null).path("items"), "eventStreamingName", name);
        request("PUT", source, spec.get("update"));
        JsonNode expected = spec.path("expectedAfterUpdate");
        assertTrue(expected.isObject() && !expected.isEmpty(), "Source update requires JSON-pointer assertions");
        await(() -> request("GET", source, null), node -> {
            var fields = expected.fields();
            while (fields.hasNext()) { var entry = fields.next(); if (!entry.getValue().equals(node.at(entry.getKey()))) return false; }
            return true;
        }, "Update source");
        request("POST", source + "/start", null);
        String running = text(spec, "runningStatus"), paused = text(spec, "pausedStatus");
        await(() -> request("GET", source, null), node -> running.equals(node.path("status").asText()), "Start source");
        request("POST", source + "/pause", null);
        await(() -> request("GET", source, null), node -> paused.equals(node.path("status").asText()), "Pause source");
        remove.run();
        assertEquals(1, createdCount("KnowledgeBase"));
    }
}
