package com.funagent.e2e.resources;

import static org.junit.jupiter.api.Assertions.*;

import com.funagent.e2e.admin.AdminApiTestBase;
import okhttp3.*;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** Real HTTP multipart requests rejected before signing, OSS transfer or Skill import. */
@Tag("management")
class SkillUploadAccessE2ETest extends AdminApiTestBase {
    private static final OkHttpClient HTTP = new OkHttpClient();

    private void rejectedUpload(String auth, boolean includeFile, int status) throws Exception {
        var form = new MultipartBody.Builder().setType(MultipartBody.FORM);
        if (includeFile) {
            form.addFormDataPart("file", "test.zip", RequestBody.create("synthetic test archive", MediaType.get("application/zip")));
        } else {
            form.addFormDataPart("unused", "missing-file");
        }
        var builder = new Request.Builder().url(config.getApiUrl(
                "/developer/workspaces/" + ws + "/skill-actions/upload")).post(form.build());
        if (auth != null) builder.header("Cookie", auth);
        try (var response = HTTP.newCall(builder.build()).execute()) {
            var json = MAPPER.readTree(response.body().string());
            assertEquals(status, response.code(), json.path("message").asText());
            assertFalse(json.path("successResponse").asBoolean());
        }
    }

    @Test void anonymousCannotUploadSkillFiles() throws Exception { rejectedUpload(null, true, 401); }

    @Test void ungrantedWorkspaceCannotUploadSkillFiles() throws Exception {
        rejectedUpload(developer(user(group())), true, 403);
    }

    @Test void missingFileIsRejectedLocallyForAuthorizedWorkspace() throws Exception {
        String id = user(group()); grants("/manage/users/" + id, ws, "SELECTED");
        rejectedUpload(developer(id), false, 400);
    }
}
