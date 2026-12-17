package com.funagent.e2e.config;

import static org.junit.jupiter.api.Assertions.*;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.file.Path;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Required runtime/artifact fields from the published AgentCore create contracts. */
class CloudFixturesExampleTest {
    private JsonNode create(String resource) throws Exception {
        return new ObjectMapper().readTree(Path.of("cloud-fixtures.example.json").toFile())
                .path("resources").path(resource).path("create");
    }

    @ParameterizedTest
    @ValueSource(strings = {"managed-agents", "custom-agents"})
    void agentExampleIncludesRequiredRuntime(String resource) throws Exception {
        JsonNode runtime = create(resource).path("runtime");
        assertTrue(runtime.isObject(), resource + " requires runtime");
        assertTrue(Set.of("INTERACTIVE", "STANDARD", "HEAVY")
                .contains(runtime.path("compute").path("computeClass").asText()),
                resource + " requires a supported runtime.compute.computeClass");
        assertTrue(Set.of("DISABLED", "AFFINITY", "ISOLATED_COOKIE", "ISOLATED_HEADER_FIELD")
                .contains(runtime.path("sessionPolicy").path("type").asText()),
                resource + " requires a supported runtime.sessionPolicy.type");
    }

    @Test
    void customImageExampleIncludesRequiredArtifact() throws Exception {
        JsonNode body = create("custom-agents"), artifact = body.path("artifact");
        assertTrue(artifact.isObject(), "CustomAgent requires artifact even with customImage");
        JsonNode port = artifact.path("port");
        assertTrue(port.isIntegralNumber() && port.asLong() >= 1 && port.asLong() <= 65535,
                "artifact.port must be a valid container TCP port");
        assertEquals("custom", artifact.path("container").path("type").asText(),
                "The customImage example requires artifact.container.type=custom");
        assertFalse(body.path("customImage").path("image").asText().isBlank(),
                "Custom image mode requires customImage.image");
    }
}
