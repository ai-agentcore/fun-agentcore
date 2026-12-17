import { beforeEach, describe, expect, it, vi } from "vitest";
import { request } from "./client";
import {
  findAgentCoreServiceEndpoint,
  getAgentCoreServiceEndpointApiKey,
  listAgentCoreServiceEndpoints,
  resolveAgentCoreServiceEndpointUrl,
} from "./agentCoreServiceEndpoints";

vi.mock("./client", () => ({ request: vi.fn() }));

const requestMock = vi.mocked(request);

describe("AgentCore Service Endpoint API", () => {
  beforeEach(() => requestMock.mockReset());

  it("lists every endpoint page for the selected Agent", async () => {
    requestMock
      .mockResolvedValueOnce({
        data: {
          items: [
            {
              serviceEndpointId: "se-1",
              target: { agentId: "agent /1" },
            },
          ],
          nextToken: "next page",
        },
      })
      .mockResolvedValueOnce({
        data: {
          items: [
            {
              serviceEndpointId: "se-2",
              target: { agentId: "agent /1" },
            },
          ],
        },
      });

    await expect(
      listAgentCoreServiceEndpoints("ws /1", "agent /1"),
    ).resolves.toHaveLength(2);
    expect(requestMock).toHaveBeenNthCalledWith(
      1,
      "/developer/workspaces/ws%20%2F1/service-endpoints?agentId=agent+%2F1&maxResults=100",
    );
    expect(requestMock).toHaveBeenNthCalledWith(
      2,
      "/developer/workspaces/ws%20%2F1/service-endpoints?agentId=agent+%2F1&maxResults=100&nextToken=next+page",
    );
  });

  it("gets sensitive credentials through the isolated operation", async () => {
    requestMock.mockResolvedValueOnce({
      data: {
        serviceEndpointId: "se /1",
        apiKey: "secret",
        apiKeyName: "X-AgentCore-Api-Key",
      },
    });

    await expect(
      getAgentCoreServiceEndpointApiKey("ws-1", "se /1"),
    ).resolves.toMatchObject({ apiKey: "secret" });
    expect(requestMock).toHaveBeenCalledWith(
      "/developer/workspaces/ws-1/service-endpoints/se%20%2F1/api-key/get",
      { method: "POST" },
    );
  });

  it("prefers a ready default latest endpoint and its public address", () => {
    const endpoint = findAgentCoreServiceEndpoint(
      [
        {
          serviceEndpointId: "se-old",
          endpointType: "DEFAULT",
          status: "READY",
          target: { agentId: "agent-1", agentVersion: "1" },
          accessUrls: [{ accessType: "VPC", status: "READY", url: "vpc" }],
        },
        {
          serviceEndpointId: "se-latest",
          endpointType: "DEFAULT",
          status: "READY",
          target: { agentId: "agent-1", agentVersion: "latest" },
          accessUrls: [
            { accessType: "VPC", status: "READY", url: "vpc-latest" },
            {
              accessType: "INTERNET",
              status: "READY",
              url: "https://agent.example.com",
            },
          ],
        },
      ],
      "agent-1",
    );

    expect(endpoint?.serviceEndpointId).toBe("se-latest");
    expect(endpoint && resolveAgentCoreServiceEndpointUrl(endpoint)).toBe(
      "https://agent.example.com",
    );
  });
});
