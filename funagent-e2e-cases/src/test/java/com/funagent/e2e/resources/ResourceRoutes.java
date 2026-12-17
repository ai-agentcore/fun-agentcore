package com.funagent.e2e.resources;

import java.util.stream.Stream;

final class ResourceRoutes {
    private ResourceRoutes() {}

    static Stream<String> catalogs() {
        return Stream.of(
                "agents",
                "managed-agents",
                "custom-agents",
                "external-agents",
                "model-connections",
                "models",
                "credentials",
                "mcp-servers",
                "knowledge-base-connections",
                "knowledge-bases",
                "skills",
                "memorystores",
                "service-endpoints");
    }

    static String pageQuery(String resource, boolean admin) {
        if (resource.equals("skills")) return "?pageNo=1&pageSize=10";
        if (resource.equals("agents")) return admin ? "?pageNumber=1&pageSize=10" : "";
        return "?maxResults=10";
    }
}
