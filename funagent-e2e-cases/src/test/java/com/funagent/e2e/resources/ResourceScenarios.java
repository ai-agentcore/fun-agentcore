package com.funagent.e2e.resources;

import java.util.stream.Stream;

/** Public FunAgent resource contracts; knowledge bases and Skills have dedicated lifecycle cases. */
final class ResourceScenarios {
    record Resource(String route, String type, String idField, String pathField, String updateMethod) {}

    static Stream<Resource> writable() {
        return Stream.of(
                new Resource("managed-agents", "ManagedAgent", "agentId", "agentId", "PATCH"),
                new Resource("custom-agents", "CustomAgent", "agentId", "agentId", "PATCH"),
                new Resource("external-agents", "ExternalAgent", "agentId", "agentId", "PATCH"),
                new Resource("model-connections", "ModelConnection", "connectionId", "connectionId", "PATCH"),
                new Resource("models", "Model", "modelId", "modelId", "PATCH"),
                new Resource("credentials", "Credential", "credentialId", "credentialId", "PUT"),
                new Resource("mcp-servers", "Mcp", "mcpServerId", "mcpServerId", "PUT"),
                new Resource("memorystores", "MemoryStore", "memoryStoreId", "memoryStoreName", "PUT"));
    }
}
