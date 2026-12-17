package com.funagent.e2e.resources;

import com.funagent.e2e.admin.AdminApiTestBase;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

/** Anonymous list requests must be rejected without any AgentCore credentials. */
@Tag("management")
class ResourceListAuthenticationE2ETest extends AdminApiTestBase {
    static Stream<String> routes() {
        return Stream.concat(
                Stream.of("/manage/resources/workspaces", "/developer/workspaces"),
                ResourceRoutes.catalogs()
                        .flatMap(
                                resource ->
                                        Stream.of(
                                                "/manage/resources/workspaces/e2e-no-access/"
                                                        + resource,
                                                "/developer/workspaces/e2e-no-access/"
                                                        + resource)));
    }

    @ParameterizedTest
    @MethodSource("routes")
    void anonymousCannotListResources(String route) throws Exception {
        rejected("GET", route, null, null, 401);
    }
}
