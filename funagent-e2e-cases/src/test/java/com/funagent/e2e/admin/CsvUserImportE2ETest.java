package com.funagent.e2e.admin;

import static org.junit.jupiter.api.Assertions.*;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.Duration;
import java.util.Map;
import okhttp3.*;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Exercises the real multipart -> background job -> local users/groups boundary. */
@Tag("management")
class CsvUserImportE2ETest extends AdminApiTestBase {
    private static final OkHttpClient HTTP = new OkHttpClient.Builder()
            .callTimeout(Duration.ofSeconds(30)).build();

    @Test
    void chineseTemplateCreatesOneLocalGroupWithoutWorkspaceGrants() throws Exception {
        String name = "CSV研发,组-" + suffix;
        String first = "csv-a-" + suffix;
        String second = "csv-b-" + suffix;
        JsonNode task = importCsv("\uFEFF用户名,邮箱地址,用户组名称\r\n"
                + first + "," + first + "@example.com,\"" + name + "\"\r\n"
                + second + "," + second + "@example.com,\"" + name + "\"\r\n");
        JsonNode group = ok("GET", "/user-groups/lookup/by-name?name=" + query(name), null);
        String groupId = text(group, "id");
        track("/user-groups/" + groupId);
        JsonNode a = importedUser(first);
        JsonNode b = importedUser(second);
        assertImported(task, 2, 2);
        assertEquals(groupId, a.path("userGroupId").asText());
        assertEquals(groupId, b.path("userGroupId").asText());
        assertFalse(group.path("isDefault").asBoolean());
        assertEquals(1, ok("GET", "/user-groups?name=" + query(name), null).path("total").asInt());
        assertEquals(0, ok("GET", "/user-groups/" + groupId + "/workspaces", null).size());
        assertEquals(0, ok("GET", "/manage/users/" + text(a, "id") + "/workspaces", null).size());
    }

    @Test
    void chinesePasswordColumnReusesGroupAndItsExistingWorkspaceGrant() throws Exception {
        String groupId = group();
        String groupName = text(ok("GET", "/user-groups/" + groupId, null), "name");
        grants("/user-groups/" + groupId, ws, "SELECTED");
        String username = "csv-cn-" + suffix;
        JsonNode task = importCsv("用户名,邮箱地址,用户组名称,初始密码\n"
                + username + "," + username + "@example.com," + groupName + ",\"" + password + ",csv\"\n");
        JsonNode user = importedUser(username);
        assertImported(task, 1, 1);
        assertEquals(groupId, user.path("userGroupId").asText());
        assertFalse(login("/developer/login",
                Map.of("email", username + "@example.com", "password", password + ",csv"),
                "auth_token_developer").isBlank());
        find(ok("GET", "/manage/users/" + text(user, "id") + "/workspaces", null), "workspaceId", ws);
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void englishIdFormatStillWorks(boolean withPassword) throws Exception {
        String groupId = group();
        String username = "csv-en-" + suffix;
        JsonNode task = importCsv("username,email,userGroupId" + (withPassword ? ",initialPassword" : "")
                + "\n" + username + "," + username + "@example.com," + groupId
                + (withPassword ? "," + password : "") + "\n");
        JsonNode user = importedUser(username);
        assertImported(task, 1, 1);
        assertEquals(groupId, user.path("userGroupId").asText());
        assertFalse(login("/developer/login", Map.of("email", username + "@example.com",
                "password", withPassword ? password : username + "@example.com"),
                "auth_token_developer").isBlank());
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "用户名,邮箱地址,用户组名称,可访问的工作空间名称,资源的存储工作空间名称",
        "username,email,userGroupId,userGroupName",
        "username,用户名,email,userGroupId",
        "username,email,userGroupId,unexpected"
    })
    void invalidHeadersFailBeforeCreatingRows(String header) throws Exception {
        long before = ok("GET", "/user-groups", null).path("total").asLong();
        JsonNode task = importCsv(header + "\ninvalid,invalid@example.com,new-group,,,\n");
        assertEquals("FAILED", task.path("status").asText());
        assertFalse(task.path("message").asText().isBlank());
        assertEquals(before, ok("GET", "/user-groups", null).path("total").asLong());
    }

    @Test
    void reportsInvalidRowsAndImportsValidRowsWithoutCreatingInvalidRowsGroup() throws Exception {
        String username = "csv-valid-" + suffix;
        String name = "csv-group-" + suffix;
        String invalidName = "csv-invalid-" + suffix;
        JsonNode task = importCsv("用户名,邮箱地址,用户组名称\n"
                + "invalid,not-an-email," + invalidName + "\n"
                + username + "," + username + "@example.com," + name + "\n");
        String groupId = text(ok("GET", "/user-groups/lookup/by-name?name=" + query(name), null), "id");
        track("/user-groups/" + groupId);
        importedUser(username);
        assertImported(task, 2, 1);
        assertEquals(1, task.path("failedUsers").size());
        assertTrue(task.path("failedUsers").get(0).path("reason").asText().contains("邮箱"));
        rejected("GET", "/user-groups/lookup/by-name?name=" + query(invalidName), null, admin, 404);
    }

    @Test
    void unknownGroupIdRemainsARowFailureRatherThanCreatingAGroup() throws Exception {
        JsonNode task = importCsv("username,email,userGroupId\n"
                + "csv-missing-" + suffix + ",csv-missing-" + suffix + "@example.com,missing-" + suffix + "\n");
        assertImported(task, 1, 0);
        assertEquals(1, task.path("failedUsers").size());
        rejected("GET", "/user-groups/lookup/by-name?name=" + query("missing-" + suffix), null, admin, 404);
    }

    private JsonNode importedUser(String username) throws Exception {
        JsonNode user = ok("GET", "/manage/users/lookup/by-username?username=" + query(username), null);
        track("/manage/users/" + text(user, "id"));
        return user;
    }

    private void assertImported(JsonNode task, int total, int success) {
        assertEquals("SUCCEEDED", task.path("status").asText());
        assertEquals(total, task.path("totalRows").asInt());
        assertEquals(success, task.path("successCount").asInt());
        assertEquals(total - success, task.path("failedUsers").size());
    }

    private JsonNode importCsv(String csv) throws Exception {
        MultipartBody payload = new MultipartBody.Builder().setType(MultipartBody.FORM)
                .addFormDataPart("file", "users.csv", RequestBody.create(csv, MediaType.get("text/csv; charset=utf-8")))
                .build();
        Request request = new Request.Builder().url(config.getApiUrl("/manage/users/import-csv"))
                .header("Cookie", admin).post(payload).build();
        String taskId;
        try (Response response = HTTP.newCall(request).execute()) {
            assertEquals(200, response.code());
            JsonNode result = MAPPER.readTree(response.body().string());
            assertTrue(result.path("successResponse").asBoolean());
            taskId = text(result.path("data"), "taskId");
        }
        long deadline = System.nanoTime() + Duration.ofSeconds(15).toNanos();
        while (System.nanoTime() < deadline) {
            JsonNode task = ok("GET", "/manage/tasks/" + taskId, null);
            if (java.util.Set.of("SUCCEEDED", "FAILED", "CANCELLED").contains(task.path("status").asText())) return task;
            Thread.sleep(50);
        }
        throw new AssertionError("CSV import did not reach a terminal state");
    }
}
