import { beforeEach, describe, expect, it, vi } from "vitest";
import { request } from "./client";
import {
  addAgentCoreMemory,
  createAgentCoreMemoryStore,
  listAgentCoreMemories,
  listAgentCoreMemoryStores,
  searchAgentCoreMemories,
} from "./agentCoreMemories";

vi.mock("./client", () => ({ request: vi.fn() }));

const requestMock = vi.mocked(request);

describe("AgentCore Memory API", () => {
  beforeEach(() => requestMock.mockReset());

  it("follows MemoryStore nextToken pagination", async () => {
    requestMock
      .mockResolvedValueOnce({
        data: {
          items: [{ memoryStoreId: "m-1", memoryStoreName: "one" }],
          nextToken: "next page",
        },
      })
      .mockResolvedValueOnce({
        data: { items: [{ memoryStoreId: "m-2", memoryStoreName: "two" }] },
      });

    await expect(listAgentCoreMemoryStores("ws /1")).resolves.toHaveLength(2);
    expect(requestMock).toHaveBeenNthCalledWith(
      2,
      "/developer/workspaces/ws%20%2F1/memorystores?maxResults=100&nextToken=next+page",
    );
  });

  it("creates a MemoryStore with the native AgentCore DTO", async () => {
    requestMock.mockResolvedValueOnce({
      data: { memoryStoreId: "m-1", memoryStoreName: "customer-memory" },
    });

    await createAgentCoreMemoryStore("ws-1", {
      memoryStoreName: "customer-memory",
      description: "customer facts",
    });

    expect(requestMock).toHaveBeenCalledWith(
      "/developer/workspaces/ws-1/memorystores",
      {
        method: "POST",
        body: {
          memoryStoreName: "customer-memory",
          description: "customer facts",
        },
      },
    );
  });

  it("passes scope to list and uses native add/search paths", async () => {
    requestMock
      .mockResolvedValueOnce({ data: { items: [] } })
      .mockResolvedValueOnce({ data: { memories: [{ memoryId: "mem-1" }] } })
      .mockResolvedValueOnce({ data: { memories: [] } });

    await listAgentCoreMemories("ws-1", "store-1", {
      userId: "user /1",
      agentId: "agent-1",
    });
    await addAgentCoreMemory("ws-1", "store-1", {
      sync: true,
      text: "hello",
    });
    await searchAgentCoreMemories("ws-1", "store-1", {
      query: "hello",
      topK: 10,
    });

    expect(requestMock).toHaveBeenNthCalledWith(
      1,
      "/developer/workspaces/ws-1/memorystores/store-1/memories?userId=user+%2F1&agentId=agent-1&maxResults=100",
    );
    expect(requestMock).toHaveBeenNthCalledWith(
      2,
      "/developer/workspaces/ws-1/memorystores/store-1/memories",
      { method: "POST", body: { sync: true, text: "hello" } },
    );
    expect(requestMock).toHaveBeenNthCalledWith(
      3,
      "/developer/workspaces/ws-1/memorystores/store-1/memories/search",
      { method: "POST", body: { query: "hello", topK: 10 } },
    );
  });
});
