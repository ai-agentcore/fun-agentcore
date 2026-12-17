package com.funagent.e2e.resources;

import static org.junit.jupiter.api.Assertions.*;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.zip.ZipInputStream;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import okio.Buffer;
import org.junit.jupiter.api.Test;

/** Local mutation regressions for the E2E assertions, not substitutes for actual cloud E2E. */
class LifecycleAssertionsRegressionTest {
    private static final ObjectMapper TEST_JSON = new ObjectMapper();

    @Test void headWorkspaceLifecycleFollowsPermanentDraftContract() throws Exception {
        SkillHarness harness = new SkillHarness("HEAD", false);
        harness.createDraftSubmitRedraftResubmitPublishAndDelete();
        assertTrue(harness.headDeleteRejected);
    }

    @Test void versionedDraftCanBeDeletedWithoutRemovingPublishedContent() throws Exception {
        SkillHarness harness = new SkillHarness("VERSIONED", false);
        harness.createDraftSubmitRedraftResubmitPublishAndDelete();
        assertTrue(harness.versionedDraftDeleted);
    }

    @Test void headOverwritePrecheckIsAccepted() throws Exception {
        new SkillHarness("HEAD", false).multipartUploadPrecheckImportOverwriteAndDelete();
    }

    @Test void lockedHeadCannotProceedToOverwrite() {
        SkillHarness harness = new SkillHarness("HEAD", false);
        harness.secondPrecheckCode = "HEAD_LOCKED";
        assertThrows(AssertionError.class, harness::multipartUploadPrecheckImportOverwriteAndDelete);
        assertEquals(1, harness.imports);
    }

    @Test void realOverwriteIsVerifiedByReadingReplacementContent() throws Exception {
        SkillHarness harness = new SkillHarness("VERSIONED", false);
        harness.multipartUploadPrecheckImportOverwriteAndDelete();
        assertEquals(2, harness.imports);
    }

    @Test void ignoredOverwriteCannotPassTheOriginalLifecycleTest() {
        SkillHarness harness = new SkillHarness("VERSIONED", true);
        assertThrows(AssertionError.class, harness::multipartUploadPrecheckImportOverwriteAndDelete);
    }

    @Test void ignoredBatchEnableCannotPass() {
        assertThrows(AssertionError.class, () -> new ChunkHarness(false).enableChunkBatch("/kb/assets/asset", 1));
    }

    @Test void batchEnableReadsBackActualEnabledState() throws Exception {
        ChunkHarness harness = new ChunkHarness(true);
        harness.enableChunkBatch("/kb/assets/asset", 1);
        assertEquals(2, harness.reads);
    }

    private static final class ChunkHarness extends KnowledgeBaseLifecycleE2ETest {
        private final boolean apply;
        private boolean enabled;
        private int reads;
        ChunkHarness(boolean apply) { this.apply = apply; }
        @Override protected JsonNode request(String method, String path, Object body) {
            if (method.equals("GET")) {
                reads++;
                return TEST_JSON.valueToTree(Map.of("chunkToken", "revision", "enabled", enabled));
            }
            enabled = apply;
            return TEST_JSON.valueToTree(Map.of("chunkUpdate", Map.of("failedCount", 0)));
        }
    }

    private static final class SkillHarness extends SkillLifecycleE2ETest {
        private final String mode;
        private final boolean ignoreOverwrite;
        private final Map<String, String> versions = new LinkedHashMap<>();
        private final Map<String, String> archives = new HashMap<>();
        private String editing, pending, saved;
        private int used, uploads, imports;
        private String secondPrecheckCode;
        private boolean headDeleteRejected, versionedDraftDeleted;
        SkillHarness(String mode, boolean ignoreOverwrite) {
            this.mode = mode; this.ignoreOverwrite = ignoreOverwrite;
            name = "e2e-regression"; auth = "local-only"; workspaceId = "local";
            secondPrecheckCode = mode.equals("HEAD") ? "HEAD_EXISTS" : "DRAFT_EXISTS";
            timeout = java.time.Duration.ofMillis(10);
            editing = mode.equals("HEAD") ? "HEAD" : "1.0.0";
        }
        private JsonNode item() {
            return TEST_JSON.valueToTree(Map.of("skillName", name, "draftMode", mode, "targetVersion", "1.0.0",
                    "precheckCode", used == 0 ? "READY" : secondPrecheckCode));
        }
        @Override protected long createdCount(String type) { return used; }
        @Override protected JsonNode multipart(String path, RequestBody form) throws Exception {
            RequestBody body = ((MultipartBody) form).parts().get(0).body();
            Buffer bytes = new Buffer(); body.writeTo(bytes);
            try (var zip = new ZipInputStream(bytes.inputStream())) {
                assertEquals("SKILL.md", zip.getNextEntry().getName());
                pending = new String(zip.readAllBytes(), StandardCharsets.UTF_8);
            }
            String object = "local/" + ++uploads + ".zip"; archives.put(object, pending);
            return TEST_JSON.valueToTree(Map.of("ossObjectName", object, "items", List.of(item())));
        }
        @Override protected JsonNode request(String method, String path, Object body) {
            JsonNode input = TEST_JSON.valueToTree(body);
            if (path.equals("/skill-actions/precheck-upload-via-oss")) return TEST_JSON.valueToTree(List.of(item()));
            if (path.equals("/skill-actions/upload-via-oss")) {
                if (imports++ == 0 || !ignoreOverwrite) saved = archives.get(input.path("ossObjectName").asText());
                used = 1; versions.put(editing, "draft"); return TEST_JSON.valueToTree(editing);
            }
            if (path.equals("/skills") && method.equals("POST")) {
                if (used > 0) {
                    assertNotEquals("HEAD", mode, "HEAD is permanent; do not create another workspace");
                    editing = input.path("targetVersion").asText();
                } else used = 1;
                saved = input.path("skillCard").asText(); versions.put(editing, "draft");
                return TEST_JSON.valueToTree(editing);
            }
            if (path.endsWith("/actions/submit")) versions.put(editing, "reviewed");
            else if (path.endsWith("/actions/redraft")) versions.put(editing, "draft");
            else if (path.endsWith("/actions/publish")) versions.put("1.0.0", "online");
            else if (path.endsWith("/draft") && method.equals("DELETE")) {
                assertNotEquals("HEAD", mode, "HEAD deletion must return 400");
                versions.remove(editing); versionedDraftDeleted = true;
            } else if (path.contains("/versions/")) return TEST_JSON.valueToTree(Map.of("skillMd", saved));
            if (method.equals("GET")) {
                var list = new ArrayList<Map<String, String>>();
                versions.forEach((version, status) -> list.add(Map.of("version", version, "status", status)));
                return TEST_JSON.valueToTree(Map.of("name", name, "draftMode", mode, "editingVersion", editing, "versions", list));
            }
            return TEST_JSON.nullNode();
        }
        @Override protected void rejected(String method, String path, Object body, String auth, int... statuses) {
            assertEquals("HEAD", mode); assertEquals("DELETE", method); assertEquals(400, statuses[0]);
            headDeleteRejected = true;
        }
        @Override protected Created trackCreated(String collection, String idField, String id, String path) {
            return new Created(collection, idField, id, path);
        }
        @Override protected void deleteCreated(Created resource) { used = 0; }
    }
}
