/**
 * 从 funagent 服务端错误响应体中解析出 message 展示给用户。
 * 服务端结构示例：{ code, message, httpStatusCode, requestId, successResponse }
 */
export function getServerErrorMessage(body: unknown, fallback: string): string {
  return getServerErrorBody(body, fallback).message;
}

export interface ServerErrorDetails {
  message: string;
  code?: string;
  requestId?: string;
}

export function getServerErrorBody(
  body: unknown,
  messageFallback: string,
): ServerErrorDetails {
  if (body != null && typeof body === "object") {
    const obj = body as {
      message?: unknown;
      code?: unknown;
      requestId?: unknown;
    };
    return {
      message:
        typeof obj.message === "string" && obj.message.trim()
          ? obj.message.trim()
          : messageFallback,
      code: typeof obj.code === "string" ? obj.code : undefined,
      requestId: typeof obj.requestId === "string" ? obj.requestId : undefined,
    };
  }
  return { message: messageFallback };
}
