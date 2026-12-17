package com.funagent.e2e.config;

import java.net.URI;
import java.util.Map;

/** Explicit target; never defaults to the manually running 8080/8082 service. */
public final class E2eConfig {
    public final String apiBase;
    public final String adminUsername;
    public final String adminPassword;
    public final String cloudWorkspaceId;

    public E2eConfig() {
        this(System.getenv());
    }

    public E2eConfig(Map<String, String> env) {
        String base = env.getOrDefault("FUNAGENT_BASE_URL", "").trim().replaceAll("/+$", "");
        if (base.isEmpty())
            throw new IllegalStateException("Set FUNAGENT_BASE_URL to a dedicated test server");
        URI uri = URI.create(base);
        if (!("http".equals(uri.getScheme()) || "https".equals(uri.getScheme()))
                || uri.getHost() == null
                || uri.getQuery() != null
                || uri.getFragment() != null
                || uri.getUserInfo() != null)
            throw new IllegalArgumentException("Invalid FUNAGENT_BASE_URL");
        apiBase = base.endsWith("/api") ? base : base + "/api";
        adminUsername = env.getOrDefault("FUNAGENT_ADMIN_USERNAME", "admin");
        adminPassword = env.getOrDefault("FUNAGENT_ADMIN_PASSWORD", "E2e-admin-123!");
        cloudWorkspaceId = env.getOrDefault("FUNAGENT_E2E_WORKSPACE_ID", "").trim();
    }

    public String getApiUrl(String path) {
        return apiBase + (path.startsWith("/") ? path : "/" + path);
    }
}
