package com.funagent.e2e.config;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import java.util.Map;

class E2eConfigTest {
    @Test
    void requiresExplicitTarget() {
        assertThrows(IllegalStateException.class, () -> new E2eConfig(Map.of()));
    }

    @Test
    void acceptsServerRoot() {
        assertEquals(
                "http://127.0.0.1:8092/api/admins",
                new E2eConfig(Map.of("FUNAGENT_BASE_URL", "http://127.0.0.1:8092/"))
                        .getApiUrl("/admins"));
    }

    @Test
    void acceptsApiRootOnce() {
        assertEquals(
                "http://127.0.0.1:8092/api/admins",
                new E2eConfig(Map.of("FUNAGENT_BASE_URL", "http://127.0.0.1:8092/api/"))
                        .getApiUrl("admins"));
    }

    @Test
    void rejectsQueryAndCredentials() {
        for (String url :
                new String[] {
                    "file:///tmp",
                    "http://localhost?x=1",
                    "http://u:p@localhost",
                    "http://localhost/#/login"
                })
            assertThrows(
                    IllegalArgumentException.class,
                    () -> new E2eConfig(Map.of("FUNAGENT_BASE_URL", url)));
    }
}
