import { beforeEach, describe, expect, it, vi } from "vitest";
import { request } from "./client";
import { customAgentRuntimeWithComputeClass } from "../utils/agentComputeClass";
import {
  createCustomAgent,
  createExternalAgent,
  createManagedAgent,
  deleteAgentCoreAgent,
  getAgentCoreAgent,
  listAgentCoreAgents,
  updateCustomAgent,
  updateManagedAgent,
} from "./agentCoreAgents";

vi.mock("./client", () => ({ request: vi.fn() }));

const requestMock = vi.mocked(request);

describe("AgentCore Agent API", () => {
  beforeEach(() => requestMock.mockReset());

  it("gets the complete aggregate Agent list in one request", async () => {
    requestMock.mockResolvedValueOnce({
      data: {
        items: [
          {
            agentId: "managed-1",
            type: "ManagedAgent",
            name: "one",
            status: "Running",
            createdAt: "2026-11-01T00:00:00Z",
            updatedAt: "2026-11-02T00:00:00Z",
          },
          {
            agentId: "external-1",
            type: "ExternalAgent",
            name: "two",
            status: "Running",
            createdAt: "2026-11-01T00:00:00Z",
            updatedAt: "2026-11-02T00:00:00Z",
          },
        ],
        totalCount: 2,
      },
    });

    await expect(listAgentCoreAgents("ws /1")).resolves.toHaveLength(2);
    expect(requestMock).toHaveBeenCalledOnce();
    expect(requestMock).toHaveBeenCalledWith(
      "/developer/workspaces/ws%20%2F1/agents",
    );
  });

  it("routes detail and delete by Agent type", async () => {
    requestMock
      .mockResolvedValueOnce({
        data: {
          agentId: "custom /1",
          name: "custom",
          status: "Running",
          createdAt: "2026-11-01T00:00:00Z",
          updatedAt: "2026-11-02T00:00:00Z",
        },
      })
      .mockResolvedValueOnce({ data: {} });

    const detail = await getAgentCoreAgent("ws-1", "CustomAgent", "custom /1");
    await deleteAgentCoreAgent("ws-1", "ExternalAgent", "external-1");

    expect(detail.type).toBe("CustomAgent");
    expect(requestMock).toHaveBeenNthCalledWith(
      1,
      "/developer/workspaces/ws-1/custom-agents/custom%20%2F1",
    );
    expect(requestMock).toHaveBeenNthCalledWith(
      2,
      "/developer/workspaces/ws-1/external-agents/external-1",
      { method: "DELETE" },
    );
  });

  it("creates each Agent with its native type path", async () => {
    requestMock
      .mockResolvedValueOnce({
        data: { agentId: "managed-1", name: "managed", status: "Creating" },
      })
      .mockResolvedValueOnce({
        data: { agentId: "external-1", name: "external", status: "Creating" },
      });

    await createManagedAgent("ws-1", {
      name: "managed",
      model: { modelConnectionId: "conn-1", modelName: "qwen-max" },
      runtime: {
        compute: { computeClass: "INTERACTIVE" },
        sessionPolicy: { type: "DISABLED" },
      },
    });
    await createExternalAgent("ws-1", {
      name: "external",
      modelSource: "RUNTIME",
    });

    expect(requestMock).toHaveBeenNthCalledWith(
      1,
      "/developer/workspaces/ws-1/managed-agents",
      {
        method: "POST",
        body: {
          name: "managed",
          model: { modelConnectionId: "conn-1", modelName: "qwen-max" },
          runtime: {
            compute: { computeClass: "INTERACTIVE" },
            sessionPolicy: { type: "DISABLED" },
          },
        },
      },
    );
    expect(requestMock).toHaveBeenNthCalledWith(
      2,
      "/developer/workspaces/ws-1/external-agents",
      { method: "POST", body: { name: "external", modelSource: "RUNTIME" } },
    );
  });

  it("updates Managed and Custom Agent with FunAgent DTOs", async () => {
    requestMock
      .mockResolvedValueOnce({ data: { agentId: "managed-1", name: "new" } })
      .mockResolvedValueOnce({ data: { agentId: "custom-1", name: "code" } });

    await updateManagedAgent(
      "ws-1",
      "managed /1",
      { name: "new", instruction: "help users" },
      "token /1",
    );
    await updateCustomAgent("ws-1", "custom-1", { description: "code" });

    expect(requestMock).toHaveBeenNthCalledWith(
      1,
      "/developer/workspaces/ws-1/managed-agents/managed%20%2F1?clientToken=token+%2F1",
      {
        method: "PATCH",
        body: { name: "new", instruction: "help users" },
      },
    );
    expect(requestMock).toHaveBeenNthCalledWith(
      2,
      "/developer/workspaces/ws-1/custom-agents/custom-1",
      { method: "PATCH", body: { description: "code" } },
    );
  });

  it("sends Custom Agent environment variables as native name/value entries", async () => {
    requestMock.mockResolvedValueOnce({ data: { agentId: "custom-1" } });
    const body = {
      name: "custom",
      artifact: { port: 8080, container: { type: "custom" } },
      customImage: { image: "registry.example.com/test:v1" },
      environment: {
        variables: [
          { name: "APP_ENV", value: " test " },
          { name: "EMPTY", value: "" },
        ],
      },
    };
    await createCustomAgent("ws-1", body);
    expect(requestMock).toHaveBeenCalledWith(
      "/developer/workspaces/ws-1/custom-agents",
      { method: "POST", body },
    );
  });

  it("explicitly clears variables on update without resending runtime or role", async () => {
    requestMock.mockResolvedValueOnce({ data: { agentId: "custom-1" } });
    await updateCustomAgent("ws-1", "custom-1", {
      environment: { variables: [] },
    });
    expect(requestMock).toHaveBeenCalledWith(
      "/developer/workspaces/ws-1/custom-agents/custom-1",
      { method: "PATCH", body: { environment: { variables: [] } } },
    );
  });

  it("sends the selected compute class on Custom Agent create and update", async () => {
    requestMock.mockResolvedValue({ data: { agentId: "custom-1" } });
    await createCustomAgent("ws-1", {
      name: "custom",
      runtime: customAgentRuntimeWithComputeClass(undefined, "STANDARD"),
    });
    await updateCustomAgent("ws-1", "custom-1", {
      runtime: customAgentRuntimeWithComputeClass(
        {
          compute: { computeClass: "STANDARD" },
          sessionPolicy: { type: "AFFINITY" },
          hpa: { enabled: false },
        },
        "HEAVY",
      ),
    });
    expect(requestMock).toHaveBeenNthCalledWith(
      1,
      "/developer/workspaces/ws-1/custom-agents",
      {
        method: "POST",
        body: {
          name: "custom",
          runtime: { compute: { computeClass: "STANDARD" } },
        },
      },
    );
    expect(requestMock).toHaveBeenNthCalledWith(
      2,
      "/developer/workspaces/ws-1/custom-agents/custom-1",
      {
        method: "PATCH",
        body: {
          runtime: {
            compute: { computeClass: "HEAVY" },
            sessionPolicy: { type: "AFFINITY" },
            hpa: { enabled: false },
          },
        },
      },
    );
  });
});
