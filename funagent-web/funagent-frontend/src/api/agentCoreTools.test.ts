import { beforeEach, describe, expect, it, vi } from "vitest";
import { request } from "./client";
import {
  createAgentCoreMcpServer,
  deleteAgentCoreMcpServer,
  getConfiguredMemoryMcpTemplate,
  getAgentCoreMcpMarketItem,
  getAgentCoreMcpServer,
  getAgentCoreSkill,
  getAgentCoreSkillVersion,
  installAgentCoreMcpMarketItem,
  listAgentCoreMcpMarketItems,
  listAgentCoreMcpTools,
  listAgentCoreMcpServers,
  listAgentCoreSkills,
  updateAgentCoreMcpServer,
} from "./agentCoreTools";

vi.mock("./client", () => ({ request: vi.fn() }));

const requestMock = vi.mocked(request);

describe("agentCoreTools", () => {
  beforeEach(() => requestMock.mockReset());

  it("loads a knowledge template detail with its install schema", async () => {
    requestMock.mockResolvedValueOnce({
      data: {
        marketItemId: "template /1",
        officialTag: "KNOWLEDGE_BASE",
        templateInputSchema: '{"type":"object"}',
      },
    });
    await expect(
      getAgentCoreMcpMarketItem("ws /1", "template /1"),
    ).resolves.toMatchObject({ officialTag: "KNOWLEDGE_BASE" });
    expect(requestMock).toHaveBeenCalledWith(
      "/developer/workspaces/ws%20%2F1/mcp-market/items/template%20%2F1",
    );
  });

  it("follows MCP nextToken pagination", async () => {
    requestMock
      .mockResolvedValueOnce({
        data: {
          items: [{ mcpServerId: "mcp-1", name: "one" }],
          nextToken: "next-1",
        },
      })
      .mockResolvedValueOnce({
        data: { items: [{ mcpServerId: "mcp-2", name: "two" }] },
      });

    await expect(listAgentCoreMcpServers("ws-1")).resolves.toHaveLength(2);
    expect(requestMock).toHaveBeenNthCalledWith(
      2,
      "/developer/workspaces/ws-1/mcp-servers?maxResults=100&nextToken=next-1",
    );
  });

  it("follows AgentCore Skill page pagination", async () => {
    requestMock
      .mockResolvedValueOnce({
        data: {
          pageItems: [{ name: "skill-one" }],
          pageNumber: 1,
          pagesAvailable: 2,
        },
      })
      .mockResolvedValueOnce({
        data: {
          pageItems: [{ name: "skill-two" }],
          pageNumber: 2,
          pagesAvailable: 2,
        },
      });

    await expect(listAgentCoreSkills("ws-1")).resolves.toHaveLength(2);
    expect(requestMock).toHaveBeenNthCalledWith(
      2,
      "/developer/workspaces/ws-1/skills?pageNo=2&pageSize=50",
    );
  });

  it.each([
    {
      caseName: "an empty first authorized page",
      pages: [[], [{ name: "allowed-on-page-2" }]],
      expectedNames: ["allowed-on-page-2"],
    },
    {
      caseName: "an empty middle authorized page",
      pages: [
        [{ name: "allowed-on-page-1" }],
        [],
        [{ name: "allowed-on-page-3" }],
      ],
      expectedNames: ["allowed-on-page-1", "allowed-on-page-3"],
    },
    {
      caseName: "no authorized Skill on any page",
      pages: [[], [], []],
      expectedNames: [],
    },
  ])(
    "loads every advertised Skill page with $caseName",
    async ({ pages, expectedNames }) => {
      pages.forEach((pageItems, index) => {
        requestMock.mockResolvedValueOnce({
          data: {
            pageItems,
            pageNumber: index + 1,
            pagesAvailable: pages.length,
          },
        });
      });

      const items = await listAgentCoreSkills("ws-1");

      expect(items.map((item) => item.name)).toEqual(expectedNames);
      expect(requestMock).toHaveBeenCalledTimes(pages.length);
      pages.forEach((_, index) => {
        expect(requestMock).toHaveBeenNthCalledWith(
          index + 1,
          `/developer/workspaces/ws-1/skills?pageNo=${index + 1}&pageSize=50`,
        );
      });
    },
  );

  it("creates an MCP Server with the FunAgent DTO", async () => {
    requestMock.mockResolvedValueOnce({
      data: { mcpServerId: "mcp-1", name: "remote-tools" },
    });

    await createAgentCoreMcpServer(
      "ws /1",
      {
        name: "remote-tools",
        type: "DIRECT_PROXY",
        protocol: "StreamableHTTP",
        addresses: ["https://example.com/mcp"],
      },
      "token /1",
    );

    expect(requestMock).toHaveBeenCalledWith(
      "/developer/workspaces/ws%20%2F1/mcp-servers?clientToken=token+%2F1",
      {
        method: "POST",
        body: {
          name: "remote-tools",
          type: "DIRECT_PROXY",
          protocol: "StreamableHTTP",
          addresses: ["https://example.com/mcp"],
        },
      },
    );
  });

  it("filters MCP servers and installs a memory market template", async () => {
    requestMock
      .mockResolvedValueOnce({
        data: {
          items: [{ marketItemId: "memory-template", officialTag: "MEMORY" }],
        },
      })
      .mockResolvedValueOnce({
        data: { mcpServerId: "memory-mcp", name: "customer-memory" },
      });

    await expect(
      listAgentCoreMcpMarketItems("ws-1", { officialTag: "MEMORY" }),
    ).resolves.toHaveLength(1);
    await installAgentCoreMcpMarketItem(
      "ws-1",
      "memory-template",
      "1.0.0",
      { name: "customer-memory", customTags: ["customer-memory"] },
      "token-1",
    );

    expect(requestMock).toHaveBeenNthCalledWith(
      1,
      "/developer/workspaces/ws-1/mcp-market/items?maxResults=100&officialTag=MEMORY",
    );
    expect(requestMock).toHaveBeenNthCalledWith(
      2,
      "/developer/workspaces/ws-1/mcp-market/items/memory-template/install?templateVersion=1.0.0&clientToken=token-1",
      {
        method: "POST",
        body: { name: "customer-memory", customTags: ["customer-memory"] },
      },
    );
  });

  it("loads the explicitly configured memory MCP template", async () => {
    requestMock.mockResolvedValueOnce({
      data: {
        marketItemId: "memory-template",
        officialTag: "MEMORY",
        templateVersion: "1.0.0",
      },
    });

    await expect(getConfiguredMemoryMcpTemplate("ws-1")).resolves.toMatchObject(
      {
        marketItemId: "memory-template",
        officialTag: "MEMORY",
      },
    );
    expect(requestMock).toHaveBeenCalledWith(
      "/developer/workspaces/ws-1/mcp-market/memory-template",
    );
  });

  it("passes MCP association filters to AgentCore", async () => {
    requestMock.mockResolvedValueOnce({ data: { items: [] } });

    await listAgentCoreMcpServers("ws-1", {
      officialTag: "MEMORY",
      customTag: "customer-memory",
      usageActive: true,
    });

    expect(requestMock).toHaveBeenCalledWith(
      "/developer/workspaces/ws-1/mcp-servers?maxResults=100&customTag=customer-memory&officialTag=MEMORY&usageActive=true",
    );
  });

  it("gets, updates and deletes an MCP Server", async () => {
    requestMock
      .mockResolvedValueOnce({
        data: { mcpServerId: "mcp /1", name: "remote-tools" },
      })
      .mockResolvedValueOnce({ data: {} })
      .mockResolvedValueOnce({ data: {} });

    await getAgentCoreMcpServer("ws-1", "mcp /1");
    await updateAgentCoreMcpServer(
      "ws-1",
      "mcp /1",
      { description: "updated" },
      "token-1",
    );
    await deleteAgentCoreMcpServer("ws-1", "mcp /1");

    expect(requestMock).toHaveBeenNthCalledWith(
      1,
      "/developer/workspaces/ws-1/mcp-servers/mcp%20%2F1",
    );
    expect(requestMock).toHaveBeenNthCalledWith(
      2,
      "/developer/workspaces/ws-1/mcp-servers/mcp%20%2F1?clientToken=token-1",
      { method: "PUT", body: { description: "updated" } },
    );
    expect(requestMock).toHaveBeenNthCalledWith(
      3,
      "/developer/workspaces/ws-1/mcp-servers/mcp%20%2F1",
      { method: "DELETE" },
    );
  });

  it("loads all MCP tools and Skill details", async () => {
    requestMock
      .mockResolvedValueOnce({
        data: { items: [{ toolName: "search" }], nextToken: "next-1" },
      })
      .mockResolvedValueOnce({ data: { items: [{ toolName: "fetch" }] } })
      .mockResolvedValueOnce({ data: { name: "research", versions: [] } })
      .mockResolvedValueOnce({
        data: { name: "research", skillMd: "# Research" },
      });

    await expect(listAgentCoreMcpTools("ws-1", "mcp-1")).resolves.toHaveLength(
      2,
    );
    await getAgentCoreSkill("ws-1", "research / web");
    await getAgentCoreSkillVersion("ws-1", "research / web", "1.0 / stable");

    expect(requestMock).toHaveBeenNthCalledWith(
      2,
      "/developer/workspaces/ws-1/mcp-servers/mcp-1/tools?maxResults=100&nextToken=next-1",
    );
    expect(requestMock).toHaveBeenNthCalledWith(
      3,
      "/developer/workspaces/ws-1/skills/research%20%2F%20web",
    );
    expect(requestMock).toHaveBeenNthCalledWith(
      4,
      "/developer/workspaces/ws-1/skills/research%20%2F%20web/versions/1.0%20%2F%20stable",
    );
  });
});
