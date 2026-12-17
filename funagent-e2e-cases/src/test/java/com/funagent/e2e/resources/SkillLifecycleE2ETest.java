package com.funagent.e2e.resources;

import static org.junit.jupiter.api.Assertions.*;

import com.fasterxml.jackson.databind.JsonNode;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import okhttp3.*;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("cloud-write")
class SkillLifecycleE2ETest extends CloudWriteTestBase {
    private String skillPath() { return "/skills/" + query(name); }

    private byte[] archive(String description, String instructions) throws Exception {
        var bytes = new ByteArrayOutputStream();
        try (var zip = new ZipOutputStream(bytes)) {
            zip.putNextEntry(new ZipEntry("SKILL.md"));
            zip.write(("---\nname: " + name + "\ndescription: " + description + "\n---\n\n" + instructions + "\n")
                    .getBytes(StandardCharsets.UTF_8));
            zip.closeEntry();
        }
        return bytes.toByteArray();
    }

    @Test void multipartUploadPrecheckImportOverwriteAndDelete() throws Exception {
        long before = createdCount("Skill");
        String original = "original-" + name, replacement = "replacement-" + name;
        var form = new MultipartBody.Builder().setType(MultipartBody.FORM)
                .addFormDataPart("file", name + ".zip", RequestBody.create(archive("Synthetic E2E Skill", original), MediaType.get("application/zip"))).build();
        JsonNode prepared = multipart("/skill-actions/upload", form);
        assertEquals(before, createdCount("Skill"), "Uploading and prechecking must not create a Skill");
        JsonNode item = onlySkill(prepared.path("items"));
        JsonNode checked = request("POST", "/skill-actions/precheck-upload-via-oss", Map.of("ossObjectName", text(prepared, "ossObjectName")));
        onlySkill(checked);
        request("POST", "/skill-actions/upload-via-oss", importBody(prepared, item, false));
        Created created = trackCreated("skills", "name", name, skillPath());
        JsonNode detail = request("GET", skillPath(), null); assertEquals(name, text(detail, "name"));
        assertEquals(before + 1, createdCount("Skill"));
        String version = text(detail, "editingVersion");
        assertTrue(request("GET", skillPath() + "/versions/" + query(version), null).path("skillMd").asText().contains(original));
        var changed = new MultipartBody.Builder().setType(MultipartBody.FORM)
                .addFormDataPart("file", name + ".zip", RequestBody.create(archive("Replacement E2E Skill", replacement), MediaType.get("application/zip"))).build();
        JsonNode update = multipart("/skill-actions/upload", changed);
        JsonNode existing = onlySkill(update.path("items"));
        assertEquals("HEAD".equals(existing.path("draftMode").asText()) ? "HEAD_EXISTS" : "DRAFT_EXISTS", existing.path("precheckCode").asText());
        request("POST", "/skill-actions/upload-via-oss", importBody(update, existing, true));
        String editing = text(request("GET", skillPath(), null), "editingVersion");
        JsonNode updated = await(() -> request("GET", skillPath() + "/versions/" + query(editing), null),
                node -> node.path("skillMd").asText().contains(replacement), "Overwrite Skill draft content");
        assertFalse(updated.path("skillMd").asText().contains(original));
        assertEquals(before + 1, createdCount("Skill"), "Updating a draft must not consume another creation quota");
        deleteCreated(created);
        assertEquals(before, createdCount("Skill"));
    }

    @Test void createDraftSubmitRedraftResubmitPublishAndDelete() throws Exception {
        Map<String, Object> card = Map.of("name", name, "description", "Synthetic E2E Skill", "skillMd",
                "---\nname: " + name + "\ndescription: Synthetic E2E Skill\n---\n\nTest instructions.\n");
        request("POST", "/skills", Map.of("skillName", name, "targetVersion", "1.0.0", "skillCard", MAPPER.writeValueAsString(card)));
        Created created = trackCreated("skills", "name", name, skillPath());
        String version = text(request("GET", skillPath(), null), "editingVersion");
        String action = skillPath() + "/versions/" + query(version) + "/actions/";
        request("POST", action + "submit", Map.of());
        awaitVersion(version, Set.of("reviewing", "reviewed"));
        request("POST", action + "redraft", Map.of());
        awaitVersion(version, Set.of("draft"));
        request("POST", action + "submit", Map.of());
        awaitVersion(version, Set.of("reviewed"));
        String published = version.equals("HEAD") ? "1.0.0" : version;
        request("POST", skillPath() + "/versions/" + query(published) + "/actions/publish",
                Map.of("commitMsg", "Synthetic E2E release", "updateLatestLabel", true));
        awaitVersion(published, Set.of("online"));
        // HEAD remains a permanent workspace; only VERSIONED drafts can be deleted.
        if ("HEAD".equals(request("GET", skillPath(), null).path("draftMode").asText())) {
            rejected("DELETE", base(skillPath() + "/draft"), null, auth, 400);
            request("GET", skillPath() + "/versions/HEAD", null);
        } else {
            request("POST", "/skills", Map.of("skillName", name, "basedOnVersion", published, "targetVersion", "1.0.1"));
            request("DELETE", skillPath() + "/draft", null);
        }
        request("GET", skillPath() + "/versions/" + query(published), null);
        assertEquals(1, createdCount("Skill"));
        deleteCreated(created);
    }

    private JsonNode onlySkill(JsonNode items) {
        assertTrue(items.isArray()); assertEquals(1, items.size());
        JsonNode item = items.get(0); assertEquals(name, text(item, "skillName"));
        assertTrue(Set.of("READY", "VERSION_ADJUSTED", "DRAFT_EXISTS", "HEAD_EXISTS").contains(item.path("precheckCode").asText()), item.path("reason").asText());
        return item;
    }

    private Map<String, Object> importBody(JsonNode upload, JsonNode item, boolean overwrite) {
        var body = new LinkedHashMap<String, Object>();
        body.put("ossObjectName", text(upload, "ossObjectName")); body.put("overwrite", overwrite);
        String version = item.path("targetVersion").asText();
        // In HEAD mode targetVersion would publish; this case only tests saving the editing draft.
        if (!item.path("draftMode").asText().equals("HEAD") && version.matches("\\d+\\.\\d+\\.\\d+")) body.put("targetVersion", version);
        return body;
    }

    private void awaitVersion(String version, Set<String> states) throws Exception {
        await(() -> request("GET", skillPath(), null), node -> {
            for (JsonNode item : node.path("versions"))
                if (version.equals(item.path("version").asText()) && states.contains(item.path("status").asText().toLowerCase(Locale.ROOT))) return true;
            return false;
        }, "Skill " + version + " -> " + states);
    }
}
