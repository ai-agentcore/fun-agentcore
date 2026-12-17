import type { CreateCustomAgentParamEnvironmentVariables } from "../api/dto/agentcore";

export interface EnvironmentVariableDraft {
  id: string;
  name: string;
  value: string;
}

export function environmentVariablesError(
  variables: readonly EnvironmentVariableDraft[],
): string | null {
  const names = variables.map((item) => item.name.trim());
  if (names.some((name) => !name)) return "环境变量名称不能为空";
  if (new Set(names).size !== names.length) return "环境变量名称不能重复";
  return null;
}

export function agentEnvironmentVariables(
  variables: readonly EnvironmentVariableDraft[],
): CreateCustomAgentParamEnvironmentVariables[] {
  const error = environmentVariablesError(variables);
  if (error) throw new Error(error);
  // Values may intentionally contain leading/trailing whitespace or be empty.
  return variables.map(({ name, value }) => ({ name: name.trim(), value }));
}
