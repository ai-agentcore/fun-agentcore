package com.funagent.e2e.resources;

import static org.junit.jupiter.api.Assertions.*;

import com.funagent.e2e.admin.AdminApiTestBase;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

@Tag("management")
class ResourceMutationAccessE2ETest extends AdminApiTestBase {
    static Stream<ResourceScenarios.Resource> resources() { return ResourceScenarios.writable(); }

    private Object createBody(ResourceScenarios.Resource resource) {
        if (resource.type().equals("CustomAgent")) return Map.of("name", "e2e-test",
                "roleArn", "acs:ram::1234567890123456:role/e2e-test-role");
        return Map.of(resource.type().equals("MemoryStore") ? "memoryStoreName" : "name", "e2e-test");
    }

    @ParameterizedTest @MethodSource("resources")
    void anonymousCannotCreateResources(ResourceScenarios.Resource resource) throws Exception {
        rejected("POST", "/developer/workspaces/" + ws + "/" + resource.route(), createBody(resource), null, 401);
    }

    @ParameterizedTest @MethodSource("resources")
    void workspaceGrantIsRequiredBeforeCreation(ResourceScenarios.Resource resource) throws Exception {
        rejected("POST", "/developer/workspaces/" + ws + "/" + resource.route(), createBody(resource), developer(user(group())), 403);
    }

    @ParameterizedTest @MethodSource("resources")
    void zeroCreationQuotaRejectsBeforeCloudMutation(ResourceScenarios.Resource resource) throws Exception {
        String id = user(group()); grants("/manage/users/" + id, ws, "SELECTED");
        ok("PUT", "/manage/users/" + id + "/workspaces/" + ws + "/quota", quota(resource.type(), 0));
        Reply reply = call("POST", "/developer/workspaces/" + ws + "/" + resource.route(), createBody(resource), developer(id));
        assertEquals(409, reply.status(), reply.json().path("message").asText());
        assertFalse(reply.json().path("successResponse").asBoolean());
    }

    @ParameterizedTest @MethodSource("resources")
    void selectedWorkspaceWithoutResourceCannotReadChangeOrDelete(ResourceScenarios.Resource resource) throws Exception {
        String id = user(group()); grants("/manage/users/" + id, ws, "SELECTED");
        String auth = developer(id), path = "/developer/workspaces/" + ws + "/" + resource.route() + "/e2e-unassigned";
        rejected("GET", path, null, auth, 403);
        rejected(resource.updateMethod(), path, Map.of("description", "e2e"), auth, 403);
        rejected("DELETE", path, null, auth, 403);
    }
}
