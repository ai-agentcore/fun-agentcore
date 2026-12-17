import { beforeEach, describe, expect, it, vi } from "vitest";
import { request } from "./client";
import { listAgentCoreKnowledgeBaseConnections } from "./agentCoreKnowledgeBases";

vi.mock("./client", () => ({ request: vi.fn() }));

const requestMock = vi.mocked(request);

describe("AgentCore knowledge base connection API", () => {
  beforeEach(() => requestMock.mockReset());

  it("follows nextToken pagination and keeps server-side filters", async () => {
    requestMock
      .mockResolvedValueOnce({
        data: {
          items: [{ mcpServerId: "kb-1", name: "one" }],
          nextToken: "next page",
        },
      })
      .mockResolvedValueOnce({
        data: { items: [{ mcpServerId: "kb-2", name: "two" }] },
      });

    await expect(
      listAgentCoreKnowledgeBaseConnections("ws /1", {
        name: "customer kb",
        searchType: "blur",
      }),
    ).resolves.toHaveLength(2);
    expect(requestMock).toHaveBeenNthCalledWith(
      2,
      "/developer/workspaces/ws%20%2F1/knowledge-base-connections?maxResults=100&name=customer+kb&searchType=blur&nextToken=next+page",
    );
  });
});
