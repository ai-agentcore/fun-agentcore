import type { UpdateMcpParam } from "../api/dto/agentcore";

export function isEditableMcpType(type?: string): boolean {
  return type === "CODE_PACKAGE" || hasMcpUpstream(type);
}

export function hasMcpUpstream(type?: string): boolean {
  return type === "DIRECT_PROXY" || type === "HTTP_TO_MCP";
}

export function mcpSwaggerError(
  type: string | undefined,
  value: string,
): string | null {
  if (type !== "HTTP_TO_MCP" || !value.trim()) return null;
  try {
    const parsed: unknown = JSON.parse(value);
    return parsed && typeof parsed === "object" && !Array.isArray(parsed)
      ? null
      : "OpenAPI 文档必须是 JSON 对象";
  } catch {
    return "请输入合法的 JSON 格式 OpenAPI 文档";
  }
}

export function buildMcpUpdateBody(
  type: string | undefined,
  draft: { description: string; address: string; swaggerConfig: string },
): UpdateMcpParam {
  if (!isEditableMcpType(type)) throw new Error("暂不支持编辑该工具的接入方式");
  const description = draft.description.trim();
  // Managed endpoints and deployment fields belong to AgentCore, not the remote-upstream form.
  if (type === "CODE_PACKAGE") return { description };
  const address = draft.address.trim();
  try {
    const url = new URL(address);
    if (url.protocol !== "http:" && url.protocol !== "https:")
      throw new Error();
  } catch {
    throw new Error("请输入有效的 HTTP 或 HTTPS 地址");
  }
  const swaggerError = mcpSwaggerError(type, draft.swaggerConfig);
  if (swaggerError) throw new Error(swaggerError);
  return {
    description,
    addresses: [address],
    ...(type === "HTTP_TO_MCP"
      ? { swaggerConfig: draft.swaggerConfig.trim() }
      : {}),
  };
}
