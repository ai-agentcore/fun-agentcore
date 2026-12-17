import { describe, expect, it } from "vitest";
import {
  AGENT_COMPUTE_OPTIONS,
  customAgentRuntimeWithComputeClass,
  formatAgentComputeClass,
} from "./agentComputeClass";

describe("Custom Agent compute class", () => {
  it("matches the three CPU/memory labels from the AgentCore console", () => {
    expect(AGENT_COMPUTE_OPTIONS).toEqual([
      { value: "INTERACTIVE", label: "1核 2G" },
      { value: "STANDARD", label: "2核 4G" },
      { value: "HEAVY", label: "4核 8G" },
    ]);
    expect(formatAgentComputeClass("STANDARD")).toBe("2核 4G");
    expect(formatAgentComputeClass("FUTURE_SPEC")).toBe("FUTURE_SPEC");
    expect(formatAgentComputeClass(undefined)).toBe("—");
  });

  it("retains session and scaling configuration when changing compute class", () => {
    const current = {
      compute: { computeClass: "STANDARD" },
      sessionPolicy: { type: "ISOLATED_HEADER_FIELD", headerName: "X-Session" },
      hpa: { enabled: true, minSandboxCount: 1, maxSandboxCount: 3 },
    };
    const changed = customAgentRuntimeWithComputeClass(current, "HEAVY");
    expect(changed).toEqual({ ...current, compute: { computeClass: "HEAVY" } });
    expect(current.compute.computeClass).toBe("STANDARD");
  });

  it("creates a valid compute-only update without inventing other runtime fields", () => {
    expect(
      customAgentRuntimeWithComputeClass(undefined, "INTERACTIVE"),
    ).toEqual({
      compute: { computeClass: "INTERACTIVE" },
    });
    expect(() =>
      customAgentRuntimeWithComputeClass(undefined, "unknown"),
    ).toThrow("请选择有效的资源规格");
  });
});
