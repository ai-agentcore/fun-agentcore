import { beforeEach, describe, expect, it, vi } from "vitest";
import { request } from "./client";
import {
  listAgentCoreAcrImageTags,
  listAgentCoreAcrInstances,
  listAgentCoreAcrRepositories,
} from "./agentCoreAcr";

vi.mock("./client", () => ({ request: vi.fn() }));

const requestMock = vi.mocked(request);

describe("AgentCore ACR auxiliary API", () => {
  beforeEach(() => requestMock.mockReset());

  it("lists enterprise instances under the selected workspace", async () => {
    requestMock.mockResolvedValueOnce({
      data: [{ instanceId: "cri-1", instanceName: "enterprise" }],
    });

    await expect(listAgentCoreAcrInstances("ws /1")).resolves.toHaveLength(1);
    expect(requestMock).toHaveBeenCalledWith(
      "/developer/workspaces/ws%20%2F1/acr/instances",
    );
  });

  it("passes enterprise repository and tag selectors", async () => {
    requestMock
      .mockResolvedValueOnce({
        data: [{ repoId: "repo-1", repoNamespace: "team", repoName: "agent" }],
      })
      .mockResolvedValueOnce({ data: [{ tag: "v1" }] });

    await listAgentCoreAcrRepositories("ws-1", {
      instanceType: "enterprise",
      instanceId: "cri /1",
    });
    await listAgentCoreAcrImageTags("ws-1", {
      instanceType: "enterprise",
      instanceId: "cri /1",
      repoId: "repo /1",
    });

    expect(requestMock).toHaveBeenNthCalledWith(
      1,
      "/developer/workspaces/ws-1/acr/repositories?instanceType=enterprise&instanceId=cri+%2F1",
    );
    expect(requestMock).toHaveBeenNthCalledWith(
      2,
      "/developer/workspaces/ws-1/acr/tags?instanceType=enterprise&instanceId=cri+%2F1&repoId=repo+%2F1",
    );
  });
});
