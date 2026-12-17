import { describe, expect, it } from "vitest";
import {
  agentEnvironmentVariables,
  environmentVariablesError,
} from "./agentEnvironment";

describe("Custom Agent environment variables", () => {
  it("keeps empty values and whitespace intact while trimming names", () => {
    const rows = [
      { id: "1", name: " APP_ENV ", value: " test \n" },
      { id: "2", name: "EMPTY", value: "" },
    ];
    expect(agentEnvironmentVariables(rows)).toEqual([
      { name: "APP_ENV", value: " test \n" },
      { name: "EMPTY", value: "" },
    ]);
    expect(rows[0].name).toBe(" APP_ENV ");
  });

  it("rejects duplicate trimmed names rather than silently overriding values", () => {
    expect(() =>
      agentEnvironmentVariables([
        { id: "1", name: "APP_ENV", value: "first" },
        { id: "2", name: " APP_ENV ", value: "second" },
      ]),
    ).toThrow("环境变量名称不能重复");
  });

  it("rejects a blank name even when its value is set", () => {
    expect(
      environmentVariablesError([{ id: "1", name: "  ", value: "test" }]),
    ).toBe("环境变量名称不能为空");
  });

  it("supports clearing all variables and case-sensitive names", () => {
    expect(agentEnvironmentVariables([])).toEqual([]);
    expect(
      agentEnvironmentVariables([
        { id: "1", name: "App", value: "upper" },
        { id: "2", name: "app", value: "lower" },
      ]),
    ).toHaveLength(2);
  });
});
