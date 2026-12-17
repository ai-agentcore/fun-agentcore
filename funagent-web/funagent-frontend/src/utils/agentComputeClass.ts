import type { UpdateCustomAgentParam } from "../api/dto/agentcore";

export type AgentComputeClass = "INTERACTIVE" | "STANDARD" | "HEAVY";

// Aligned with AgentCore console AgentForm/constants.ts getSpecOptions().
export const AGENT_COMPUTE_OPTIONS: ReadonlyArray<{
  value: AgentComputeClass;
  label: string;
}> = [
  { value: "INTERACTIVE", label: "1核 2G" },
  { value: "STANDARD", label: "2核 4G" },
  { value: "HEAVY", label: "4核 8G" },
];

export function isAgentComputeClass(value: string): value is AgentComputeClass {
  return AGENT_COMPUTE_OPTIONS.some((option) => option.value === value);
}

export function formatAgentComputeClass(value?: string): string {
  return (
    AGENT_COMPUTE_OPTIONS.find((option) => option.value === value)?.label ??
    value ??
    "—"
  );
}

export function customAgentRuntimeWithComputeClass(
  current: UpdateCustomAgentParam["runtime"],
  value: string,
): NonNullable<UpdateCustomAgentParam["runtime"]> {
  if (!isAgentComputeClass(value)) throw new Error("请选择有效的资源规格");
  return {
    ...current,
    compute: { ...current?.compute, computeClass: value },
  };
}
