package com.funagent.e2e.resources;

import com.funagent.e2e.admin.AdminApiTestBase;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** These requests must be denied before any SDK call, including on a backend without credentials. */
@Tag("management")
class KnowledgeBaseAccessE2ETest extends AdminApiTestBase {
    @ParameterizedTest
    @ValueSource(strings = {"", "/kb/assets", "/kb/chunks", "/kb/sources"})
    void anonymousCannotListKnowledgeBaseData(String suffix) throws Exception {
        rejected("GET", "/developer/workspaces/" + ws + "/knowledge-bases" + suffix, null, null, 401);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "/kb/assets", "/kb/chunks", "/kb/sources"})
    void userWithoutWorkspaceCannotListKnowledgeBaseData(String suffix) throws Exception {
        String auth = developer(user(group()));
        rejected("GET", "/developer/workspaces/" + ws + "/knowledge-bases" + suffix, null, auth, 403);
    }

    @ParameterizedTest
    @ValueSource(strings = {"assets", "chunks", "sources"})
    void selectedWorkspaceDoesNotGrantAnUnassignedKnowledgeBase(String resource) throws Exception {
        String id = user(group());
        grants("/manage/users/" + id, ws, "SELECTED");
        rejected("GET", "/developer/workspaces/" + ws + "/knowledge-bases/kb/" + resource,
                null, developer(id), 403);
    }
}
