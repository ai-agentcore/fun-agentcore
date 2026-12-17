package com.funagent.e2e.resources;

import static org.junit.jupiter.api.Assertions.*;

import com.funagent.e2e.admin.AdminApiTestBase;
import java.util.List;
import java.util.Map;
import okhttp3.Request;
import okhttp3.RequestBody;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

@Tag("management")
class ConversationAccessE2ETest extends AdminApiTestBase {
    private String base() { return "/developer/workspaces/" + ws + "/llm-sessions"; }
    private Map<String, Object> chat() {
        return Map.of("agentId", "e2e-agent", "runId", "e2e-run",
                "messages", List.of(Map.of("role", "user", "content", "synthetic E2E prompt")));
    }

    private void rejectedChat(Object body, String auth, int status) throws Exception {
        var request = new Request.Builder().url(config.getApiUrl(base() + "/e2e-session/chat"))
                .header("Accept", "text/event-stream, application/json")
                .post(RequestBody.create(MAPPER.writeValueAsString(body), JSON));
        if (auth != null) request.header("Cookie", auth);
        Reply reply = call(request.build());
        assertEquals(status, reply.status(), reply.json().path("message").asText());
        assertFalse(reply.json().path("successResponse").asBoolean());
    }

    @ParameterizedTest @ValueSource(strings = {"/agents", "?agentId=e2e-agent", "/e2e-session"})
    void anonymousCannotReadHistory(String suffix) throws Exception {
        rejected("GET", base() + suffix, null, null, 401);
    }

    @Test void anonymousCannotChatOrStop() throws Exception {
        rejectedChat(chat(), null, 401);
        rejected("POST", base() + "/e2e-session/runs/e2e-run/stop", Map.of(), null, 401);
    }

    @Test void allConversationOperationsRequireWorkspaceGrant() throws Exception {
        String auth = developer(user(group()));
        for (String path : List.of("/agents", "?agentId=e2e-agent", "/e2e-session"))
            rejected("GET", base() + path, null, auth, 403);
        rejectedChat(chat(), auth, 403);
        rejected("POST", base() + "/e2e-session/runs/e2e-run/stop", Map.of(), auth, 403);
    }

    @Test void historyStartsEmptyAndSelectedResourcesAreEnforcedLocally() throws Exception {
        String id = user(group()); grants("/manage/users/" + id, ws, "SELECTED");
        String auth = developer(id);
        var page = okAs("GET", base() + "/agents?pageNumber=1&pageSize=1", null, auth);
        assertTrue(page.path("data").isArray()); assertEquals(0, page.path("total").asInt());
        rejected("GET", base() + "?agentId=e2e-agent", null, auth, 403);
        rejected("GET", base() + "/e2e-session", null, auth, 404);
        rejected("POST", base() + "/e2e-session/runs/e2e-run/stop", Map.of(), auth, 404);
        rejected("GET", "/developer/workspaces/" + ws2 + "/llm-sessions/agents", null, auth, 403);
    }

    @Test void chatBodyValidationDoesNotReachAgentEndpoint() throws Exception {
        String id = user(group()); grants("/manage/users/" + id, ws, "ALL");
        rejectedChat(Map.of("messages", List.of()), developer(id), 400);
    }
}
