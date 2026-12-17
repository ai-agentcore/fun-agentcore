import { describe, expect, it } from "vitest";
import {
  buildAgentMcpCatalog,
  toggleAgentMcpBinding,
} from "./agentMcpBindings";

const servers = [
  { name: "search" },
  { name: "customer-kb", officialTag: "KNOWLEDGE_BASE", usageActive: true },
  { name: "disabled-kb", officialTag: "KNOWLEDGE_BASE", usageActive: false },
  { name: "memory", officialTag: "MEMORY", usageActive: true },
];

describe("Agent MCP and knowledge bindings", () => {
  it("lists active knowledge connections in both views without treating other tools as knowledge", () => {
    const catalog = buildAgentMcpCatalog(servers);
    expect(catalog.toolNames).toContain("customer-kb");
    expect(catalog.knowledgeNames).toEqual(["customer-kb"]);
  });

  it("keeps existing bindings visible when they are inactive or absent from the authorized catalog", () => {
    const catalog = buildAgentMcpCatalog(servers, [
      "disabled-kb",
      "existing-tool",
    ]);
    expect(catalog.toolNames).toContain("existing-tool");
    expect(catalog.knowledgeNames).toEqual(["customer-kb", "disabled-kb"]);
  });

  it("selects a knowledge binding once and removes it through the same shared tool selection", () => {
    let bindings = ["search", "memory"];
    bindings = toggleAgentMcpBinding(bindings, "customer-kb", true);
    bindings = toggleAgentMcpBinding(bindings, "customer-kb", true);
    expect(bindings).toEqual(["search", "memory", "customer-kb"]);

    bindings = toggleAgentMcpBinding(bindings, "customer-kb", false);
    expect(bindings).toEqual(["search", "memory"]);
  });

  it("preserves knowledge bindings when an ordinary tool is changed", () => {
    const bindings = toggleAgentMcpBinding(
      ["customer-kb", "search"],
      "search",
      false,
    );
    expect(bindings).toEqual(["customer-kb"]);
  });

  it("deduplicates options and existing bindings", () => {
    const catalog = buildAgentMcpCatalog(
      [...servers, servers[1]],
      ["customer-kb", "customer-kb"],
    );
    expect(
      catalog.toolNames.filter((name) => name === "customer-kb"),
    ).toHaveLength(1);
    expect(catalog.knowledgeNames).toEqual(["customer-kb"]);
    expect(
      toggleAgentMcpBinding(["customer-kb", "customer-kb"], "search", true),
    ).toEqual(["customer-kb", "search"]);
  });
});
