import { beforeEach, expect, it, vi } from "vitest";
import { request } from "./client";
import { getWorkspaceDetail, listWorkspaces } from "./workspaces";

vi.mock("./client", () => ({ request: vi.fn() }));
beforeEach(() => {
  vi.mocked(request).mockReset();
});

it("loads local grants without requiring cloud network fields", async () => {
  vi.mocked(request).mockResolvedValue({
    data: [
      {
        workspaceId: "ws-1",
        workspaceName: "one",
        effective: { accessMode: "SELECTED" },
      },
    ],
  });
  const result = await listWorkspaces();
  expect(result[0]).toMatchObject({
    id: "ws-1",
    name: "one",
    accessMode: "SELECTED",
  });
  expect(result[0]).not.toHaveProperty("networkConfiguration");
  expect(request).toHaveBeenCalledWith("/developer/workspaces", {
    method: "GET",
  });
});

it("queries only the specified workspace detail and keeps native DTO fields", async () => {
  const detail = {
    workspaceId: "ws /1",
    networkConfiguration: {
      privateIngressEnabled: true,
      vpc: { enabled: false },
    },
  };
  vi.mocked(request).mockResolvedValue({ data: detail });
  await expect(getWorkspaceDetail("ws /1")).resolves.toEqual(detail);
  expect(request).toHaveBeenCalledOnce();
  expect(request).toHaveBeenCalledWith("/developer/workspaces/ws%20%2F1", {
    method: "GET",
  });
});

it("does not turn a detail lookup failure into an unbound workspace", async () => {
  vi.mocked(request).mockRejectedValue(new Error("query failed"));
  await expect(getWorkspaceDetail("ws-1")).rejects.toThrow("query failed");
});

it("rejects missing data and a different workspace ID", async () => {
  vi.mocked(request)
    .mockResolvedValueOnce({ data: null })
    .mockResolvedValueOnce({ data: { workspaceId: "other" } });
  await expect(getWorkspaceDetail("ws-1")).rejects.toThrow("详情响应无效");
  await expect(getWorkspaceDetail("ws-1")).rejects.toThrow("详情响应无效");
});
