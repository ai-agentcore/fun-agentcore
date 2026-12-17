import { describe, expect, it } from "vitest";
import { buildAgentMemoryCatalog } from "./agentMemoryCatalog";

describe("buildAgentMemoryCatalog", () => {
  it("exposes a ready active one-to-one Memory MCP", () => {
    const result = buildAgentMemoryCatalog(
      [
        {
          memoryStoreId: "memory-1",
          memoryStoreName: "customer-memory",
          status: "Ready",
        },
      ],
      [
        {
          mcpServerId: "mcp-1",
          name: "customer-memory-mcp",
          officialTag: "MEMORY",
          customTags: ["customer-memory"],
          status: "READY",
          usageActive: true,
        },
      ],
    );

    expect(result).toEqual([
      expect.objectContaining({
        memoryStoreName: "customer-memory",
        mcpName: "customer-memory-mcp",
        unavailableReason: undefined,
      }),
    ]);
  });

  it("marks a ready MemoryStore without MCP as not enabled", () => {
    expect(
      buildAgentMemoryCatalog(
        [{ memoryStoreName: "customer-memory", status: "Ready" }],
        [],
      )[0],
    ).toEqual(
      expect.objectContaining({
        memoryStoreName: "customer-memory",
        unavailableReason: "not-enabled",
      }),
    );
  });

  it("does not allow an MCP shared by multiple MemoryStores", () => {
    const result = buildAgentMemoryCatalog(
      [
        { memoryStoreName: "memory-a", status: "Ready" },
        { memoryStoreName: "memory-b", status: "Ready" },
      ],
      [
        {
          mcpServerId: "mcp-1",
          name: "shared-memory-mcp",
          officialTag: "MEMORY",
          customTags: ["memory-a", "memory-b"],
          status: "READY",
          usageActive: true,
        },
      ],
    );

    expect(result.map((item) => item.unavailableReason)).toEqual([
      "ambiguous",
      "ambiguous",
    ]);
  });

  it("reports a Memory MCP that is still starting", () => {
    expect(
      buildAgentMemoryCatalog(
        [{ memoryStoreName: "customer-memory", status: "Ready" }],
        [
          {
            mcpServerId: "mcp-1",
            name: "customer-memory-mcp",
            officialTag: "MEMORY",
            customTags: ["customer-memory"],
            status: "CREATING",
            usageActive: true,
          },
        ],
      )[0].unavailableReason,
    ).toBe("starting");
  });
});
