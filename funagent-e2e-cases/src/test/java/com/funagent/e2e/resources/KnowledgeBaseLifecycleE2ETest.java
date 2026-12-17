package com.funagent.e2e.resources;

import static org.junit.jupiter.api.Assertions.*;

import com.fasterxml.jackson.databind.JsonNode;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.HashSet;
import java.util.Set;
import okhttp3.*;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** Full native knowledge base lifecycle over actual FunAgent HTTP, SDK, OSS and processing. */
@Tag("cloud-write")
class KnowledgeBaseLifecycleE2ETest extends CloudWriteTestBase {
    private String createBase() throws Exception {
        JsonNode created = request("POST", "/knowledge-bases?clientToken=" + name,
                Map.of("name", name, "description", "Synthetic E2E knowledge base",
                        "chunkConfiguration", Map.of("strategy", "AUTO", "maxChunkSize", 512)));
        String id = text(created, "knowledgeBaseId"), path = "/knowledge-bases/" + query(id);
        trackCreated("knowledge-bases", "knowledgeBaseId", id, path);
        await(() -> request("GET", path, null), node -> "Active".equals(node.path("status").asText()), "Create knowledge base");
        return path;
    }

    @Test void uploadProcessDownloadSearchEditChunksAndDelete() throws Exception {
        String kb = createBase();
        assertEquals(1, createdCount("KnowledgeBase"));
        request("PATCH", kb, Map.of("description", "Updated E2E description"));
        assertEquals("Updated E2E description", request("GET", kb, null).path("description").asText());
        request("PATCH", kb, MAPPER.createObjectNode().putNull("description"));
        assertFalse(request("GET", kb, null).hasNonNull("description"), "An explicit null must clear description");
        assertListed(kb.substring(kb.lastIndexOf('/') + 1));
        String marker = "funagente2e" + suffix;
        byte[] original = (marker + " is synthetic knowledge for FunAgent API E2E.\n").getBytes(StandardCharsets.UTF_8);
        var form = new MultipartBody.Builder().setType(MultipartBody.FORM)
                .addFormDataPart("file", name + ".txt", RequestBody.create(original, MediaType.get("text/plain")))
                .addFormDataPart("params", "", RequestBody.create(MAPPER.writeValueAsString(Map.of("fileName", name + ".txt")), JSON))
                .build();
        JsonNode upload = multipart(kb + "/assets/upload?clientToken=" + name + "-upload", form);
        String assetId = text(upload, "assetId"), asset = kb + "/assets/" + query(assetId);
        await(() -> request("GET", asset, null), node -> "COMPLETED".equals(node.path("status").asText()), "Process document");
        JsonNode replay = multipart(kb + "/assets/upload?clientToken=" + name + "-upload", form);
        assertEquals(assetId, text(replay, "assetId"), "Same upload token must not create a second asset");
        find(request("GET", kb + "/assets?maxResults=1", null).path("items"), "assetId", assetId);
        JsonNode download = request("GET", asset + "/download-url", null);
        try (Response response = CLOUD_HTTP.newCall(new Request.Builder().url(text(download, "downloadUrl")).build()).execute()) {
            assertEquals(200, response.code()); assertArrayEquals(original, response.body().bytes());
        }
        JsonNode chunks = request("GET", kb + "/chunks?assetId=" + query(assetId) + "&maxResults=1", null);
        assertFalse(chunks.path("items").isEmpty(), "Uploaded synthetic document must produce a chunk");
        int seq = chunks.path("items").get(0).path("chunkSeq").asInt(); assertTrue(seq >= 1);
        String chunk = asset + "/chunks/" + seq;
        JsonNode first = request("GET", chunk, null);
        assertTrue(first.path("content").asText().contains(marker));
        JsonNode search = request("POST", kb + "/search", Map.of("query", marker, "mode", "KEYWORD", "topK", 5, "rerankEnabled", false));
        assertFalse(search.path("chunks").isEmpty(), "Published document must be retrievable");
        request("PATCH", asset, Map.of("enabled", false));
        assertFalse(request("GET", asset, null).path("enabled").asBoolean(true));
        request("PATCH", asset, Map.of("enabled", true));
        JsonNode current = request("GET", chunk, null);
        JsonNode disabled = request("PATCH", chunk, Map.of("chunkToken", text(current, "chunkToken"), "enabled", false));
        assertEquals(0, disabled.path("chunkUpdate").path("failedCount").asInt(-1));
        assertFalse(request("GET", chunk, null).path("enabled").asBoolean(true));
        enableChunkBatch(asset, seq);
        String content = marker + " updated synthetic content.";
        current = request("GET", chunk, null);
        JsonNode edited = request("PATCH", chunk + "?clientToken=" + name + "-edit",
                Map.of("chunkToken", text(current, "chunkToken"), "content", content));
        assertEquals(0, edited.path("chunkUpdate").path("failedCount").asInt(-1));
        await(() -> request("GET", chunk, null), node -> content.equals(node.path("content").asText()), "Publish edited chunk");
        deleteAsset(asset);
        assertEquals(1, createdCount("KnowledgeBase"), "Documents and chunks must not consume knowledge base creation quota");
    }

    @Test void sdkUploadTicketPutCompleteAndIdempotentReplay() throws Exception {
        String kb = createBase();
        byte[] contents = "Synthetic direct-upload E2E document.\n".getBytes(StandardCharsets.UTF_8);
        Map<String, Object> params = Map.of("fileName", name + ".txt", "contentType", "text/plain");
        String begin = kb + "/assets/begin-upload?clientToken=" + name;
        JsonNode ticket = request("POST", begin, params);
        String assetId = text(ticket, "assetId"), uploadId = text(ticket, "uploadId");
        JsonNode replay = request("POST", begin, params);
        assertEquals(assetId, text(replay, "assetId")); assertEquals(uploadId, text(replay, "uploadId"));
        var put = new Request.Builder().url(text(replay, "uploadUrl")).put(RequestBody.create(contents));
        replay.path("headers").fields().forEachRemaining(entry -> put.header(entry.getKey(), entry.getValue().asText()));
        try (Response response = CLOUD_HTTP.newCall(put.build()).execute()) {
            assertTrue(response.isSuccessful(), response.body().string());
        }
        String asset = kb + "/assets/" + query(assetId);
        request("POST", asset + "/complete-upload", Map.of("uploadId", uploadId));
        request("POST", asset + "/complete-upload", Map.of("uploadId", uploadId));
        await(() -> request("GET", asset, null), node -> "COMPLETED".equals(node.path("status").asText()), "Process directly uploaded asset");
        deleteAsset(asset);
    }

    private void deleteAsset(String asset) throws Exception {
        request("DELETE", asset, null);
        await(() -> {
            Reply reply = call("GET", base(asset), null, auth);
            if (reply.status() == 404) return MAPPER.valueToTree(Map.of("status", "DELETED"));
            success(reply); return reply.json().path("data");
        }, node -> "DELETED".equals(node.path("status").asText()), "Delete document");
    }

    protected void enableChunkBatch(String asset, int seq) throws Exception {
        String chunk = asset + "/chunks/" + seq;
        JsonNode current = request("GET", chunk, null);
        JsonNode enabled = request("PATCH", asset + "/chunks", Map.of("chunks", List.of(
                Map.of("chunkSeq", seq, "chunkToken", text(current, "chunkToken"), "enabled", true))));
        assertEquals(0, enabled.path("chunkUpdate").path("failedCount").asInt(-1));
        assertTrue(request("GET", chunk, null).path("enabled").asBoolean(), "Batch update must actually enable the chunk");
    }

    private void assertListed(String id) throws Exception {
        String token = ""; Set<String> seen = new HashSet<>();
        do {
            JsonNode page = request("GET", "/knowledge-bases?maxResults=1" + (token.isEmpty() ? "" : "&nextToken=" + query(token)), null);
            assertTrue(page.path("items").isArray());
            for (JsonNode item : page.path("items")) if (id.equals(item.path("knowledgeBaseId").asText())) return;
            token = page.path("nextToken").asText("");
            if (!token.isEmpty()) assertTrue(seen.add(token), "Knowledge base cursor must advance");
        } while (!token.isEmpty());
        fail("Created knowledge base is missing from the user's catalog: " + id);
    }
}
