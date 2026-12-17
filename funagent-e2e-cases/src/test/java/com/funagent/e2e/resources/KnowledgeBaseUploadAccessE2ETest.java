package com.funagent.e2e.resources;

import static org.junit.jupiter.api.Assertions.*;

import com.funagent.e2e.admin.AdminApiTestBase;
import okhttp3.*;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** Actual multipart HTTP requests; rejected locally before any file is sent to OSS. */
@Tag("management")
class KnowledgeBaseUploadAccessE2ETest extends AdminApiTestBase {
    private static final OkHttpClient HTTP = new OkHttpClient();

    private void rejectedUpload(String auth, int status) throws Exception {
        RequestBody body = new MultipartBody.Builder().setType(MultipartBody.FORM)
                .addFormDataPart("params", "", RequestBody.create("{\"fileName\":\"test.txt\"}", JSON))
                .addFormDataPart("file", "test.txt", RequestBody.create("synthetic test data", MediaType.get("text/plain")))
                .build();
        var builder = new Request.Builder().url(config.getApiUrl(
                "/developer/workspaces/" + ws + "/knowledge-bases/kb/assets/upload?clientToken=e2e-token")).post(body);
        if (auth != null) builder.header("Cookie", auth);
        try (var response = HTTP.newCall(builder.build()).execute()) {
            var json = MAPPER.readTree(response.body().string());
            assertEquals(status, response.code(), json.path("code").asText());
            assertFalse(json.path("successResponse").asBoolean());
        }
    }

    @Test void anonymousCannotUploadKnowledgeBaseFiles() throws Exception { rejectedUpload(null, 401); }

    @Test void ungrantedWorkspaceCannotUploadKnowledgeBaseFiles() throws Exception {
        rejectedUpload(developer(user(group())), 403);
    }

    @Test void selectedWorkspaceDoesNotGrantUploadToAnUnassignedKnowledgeBase() throws Exception {
        String id = user(group()); grants("/manage/users/" + id, ws, "SELECTED");
        rejectedUpload(developer(id), 403);
    }
}
