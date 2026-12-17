import { describe, expect, it } from "vitest";
import {
  agentNetworkForWorkspace,
  workspaceVpcAccess,
} from "./agentNetworkAccess";
import type { WorkspaceDetailResult } from "../api/workspaces";

const workspace = (vpc?: {
  enabled?: boolean;
  vpcId?: string;
}): WorkspaceDetailResult => ({
  workspaceId: "ws-1",
  name: "workspace",
  networkConfiguration: { vpc },
});

describe("Agent workspace VPC access", () => {
  it("requires an enabled VPC with a nonempty binding ID", () => {
    expect(
      workspaceVpcAccess(workspace({ enabled: true, vpcId: "vpc-1" })).enabled,
    ).toBe(true);
    for (const vpc of [
      undefined,
      { enabled: false, vpcId: "vpc-1" },
      { enabled: true },
      { enabled: true, vpcId: " " },
      { vpcId: "vpc-1" },
    ]) {
      expect(workspaceVpcAccess(workspace(vpc)).enabled).toBe(false);
    }
  });

  it("disables selection while loading or when network metadata is unavailable", () => {
    expect(
      workspaceVpcAccess(workspace({ enabled: true, vpcId: "vpc-1" }), true),
    ).toMatchObject({
      enabled: false,
      reason: expect.stringContaining("读取"),
    });
    expect(workspaceVpcAccess(null)).toMatchObject({
      enabled: false,
      reason: expect.stringContaining("未获取"),
    });
    expect(workspaceVpcAccess(undefined).enabled).toBe(false);
  });

  it("treats a successful detail with no network configuration as an unbound workspace", () => {
    expect(workspaceVpcAccess({ workspaceId: "ws-1" })).toMatchObject({
      enabled: false,
      reason: expect.stringContaining("未绑定"),
    });
  });

  it("removes a previous workspace's VPC flag from the submitted DTO without changing Internet access or mutating the draft", () => {
    const draft = {
      accessInternet: { enabled: false },
      accessVpc: { enabled: true },
    };
    expect(agentNetworkForWorkspace(draft, false)).toEqual({
      accessInternet: { enabled: false },
      accessVpc: { enabled: false },
    });
    expect(draft.accessVpc.enabled).toBe(true);
    expect(agentNetworkForWorkspace(draft, true)).toBe(draft);
  });
});
