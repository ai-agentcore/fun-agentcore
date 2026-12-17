import { describe, expect, it } from "vitest";
import {
  buildMcpUpdateBody,
  hasMcpUpstream,
  isEditableMcpType,
  mcpSwaggerError,
} from "./mcpEdit";

describe("MCP editing contracts", () => {
  it("updates only a CODE_PACKAGE description, omitting platform-managed and stale upstream inputs", () => {
    const draft = {
      description: " New description ",
      address: "not-a-url",
      swaggerConfig: "not-json",
    };
    expect(buildMcpUpdateBody("CODE_PACKAGE", draft)).toEqual({
      description: "New description",
    });
    expect(hasMcpUpstream("CODE_PACKAGE")).toBe(false);
    expect(isEditableMcpType("CODE_PACKAGE")).toBe(true);
    expect(draft.address).toBe("not-a-url");
  });

  it("allows clearing a CODE_PACKAGE description without requiring any address", () => {
    expect(
      buildMcpUpdateBody("CODE_PACKAGE", {
        description: " ",
        address: "",
        swaggerConfig: "",
      }),
    ).toEqual({ description: "" });
  });

  it("keeps DIRECT_PROXY remote-address validation and excludes Swagger configuration", () => {
    const draft = {
      description: " remote ",
      address: " https://upstream.example/mcp ",
      swaggerConfig: "unused",
    };
    expect(buildMcpUpdateBody("DIRECT_PROXY", draft)).toEqual({
      description: "remote",
      addresses: ["https://upstream.example/mcp"],
    });
    expect(hasMcpUpstream("DIRECT_PROXY")).toBe(true);
    expect(() =>
      buildMcpUpdateBody("DIRECT_PROXY", { ...draft, address: "" }),
    ).toThrow("HTTP 或 HTTPS");
    expect(() =>
      buildMcpUpdateBody("DIRECT_PROXY", {
        ...draft,
        address: "file:///tmp/test",
      }),
    ).toThrow("HTTP 或 HTTPS");
  });

  it("submits HTTP_TO_MCP address and OpenAPI document without inventing authentication fields", () => {
    expect(
      buildMcpUpdateBody("HTTP_TO_MCP", {
        description: " HTTP tool ",
        address: "https://upstream.example",
        swaggerConfig: ' {"openapi":"3.0.0"} ',
      }),
    ).toEqual({
      description: "HTTP tool",
      addresses: ["https://upstream.example"],
      swaggerConfig: '{"openapi":"3.0.0"}',
    });
    expect(hasMcpUpstream("HTTP_TO_MCP")).toBe(true);
  });

  it("rejects malformed HTTP_TO_MCP documents while keeping existing optional empty-document behavior", () => {
    const draft = {
      description: "",
      address: "https://upstream.example",
      swaggerConfig: "{broken",
    };
    expect(() => buildMcpUpdateBody("HTTP_TO_MCP", draft)).toThrow(
      "合法的 JSON",
    );
    expect(() =>
      buildMcpUpdateBody("HTTP_TO_MCP", { ...draft, swaggerConfig: "[]" }),
    ).toThrow("JSON 对象");
    expect(mcpSwaggerError("HTTP_TO_MCP", "")).toBeNull();
    expect(mcpSwaggerError("CODE_PACKAGE", "{broken")).toBeNull();
  });

  it("blocks unknown types rather than submitting the remote-upstream shape", () => {
    expect(isEditableMcpType("FUTURE_TYPE")).toBe(false);
    expect(hasMcpUpstream(undefined)).toBe(false);
    expect(() =>
      buildMcpUpdateBody("FUTURE_TYPE", {
        description: "",
        address: "",
        swaggerConfig: "",
      }),
    ).toThrow("暂不支持");
  });
});
