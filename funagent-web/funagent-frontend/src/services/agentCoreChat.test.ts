import { describe, expect, it, vi } from "vitest";
import { createAgentCoreChatStreamParser } from "./agentCoreChat";

describe("AG-UI stream parser", () => {
  it("parses AG-UI text frames split across transport chunks", () => {
    const onText = vi.fn();
    const onFinished = vi.fn();
    const parser = createAgentCoreChatStreamParser({ onText, onFinished });

    parser.push(
      'event: TEXT_MESSAGE_CONTENT\r\ndata: {"type":"TEXT_MESSAGE_CONTENT","delta":"你"}\r\n',
    );
    parser.push(
      '\r\ndata: {"type":"TEXT_MESSAGE_CONTENT","delta":"好"}\n\ndata: {"type":"RUN_FINISHED"}\n\n',
    );
    parser.finish();

    expect(onText).toHaveBeenNthCalledWith(1, "你");
    expect(onText).toHaveBeenNthCalledWith(2, "你好");
    expect(onFinished).toHaveBeenCalledOnce();
  });

  it("surfaces AG-UI run errors", () => {
    const onError = vi.fn();
    const onFinished = vi.fn();
    const parser = createAgentCoreChatStreamParser({ onError, onFinished });

    parser.push('data: {"type":"RUN_ERROR","message":"model unavailable"}\n\n');
    parser.finish();

    expect(onError).toHaveBeenCalledWith("model unavailable");
    expect(onError).toHaveBeenCalledOnce();
    expect(onFinished).not.toHaveBeenCalled();
  });

  it.each(["", 'data: {"type":"TEXT_MESSAGE_CONTENT","delta":"partial"}\n\n'])(
    "treats EOF before a terminal event as an interrupted run (%j)",
    (stream) => {
      const onError = vi.fn();
      const onFinished = vi.fn();
      const parser = createAgentCoreChatStreamParser({ onError, onFinished });
      parser.push(stream);

      parser.finish();
      parser.finish();

      expect(onError).toHaveBeenCalledOnce();
      expect(onError).toHaveBeenCalledWith("Agent 响应意外中断，请重试");
      expect(onFinished).not.toHaveBeenCalled();
    },
  );

  it("accepts a final RUN_FINISHED frame without a trailing blank line", () => {
    const onError = vi.fn();
    const onFinished = vi.fn();
    const parser = createAgentCoreChatStreamParser({ onError, onFinished });
    parser.push('data: {"type":"RUN_FINISHED"}');

    parser.finish();
    parser.finish();

    expect(onFinished).toHaveBeenCalledOnce();
    expect(onError).not.toHaveBeenCalled();
  });

  it("parses a separated RUN_ERROR after an upstream frame truncated mid-line", () => {
    const onError = vi.fn();
    const onFinished = vi.fn();
    const onText = vi.fn();
    const parser = createAgentCoreChatStreamParser({
      onError,
      onFinished,
      onText,
    });
    parser.push('data: {"type":"TEXT_MESSAGE_CONTENT","delta":"par');
    parser.push(
      '\n\nevent: RUN_ERROR\ndata: {"type":"RUN_ERROR","message":"Agent 连接失败或响应中断，请稍后重试"}\n\n',
    );
    parser.finish();

    expect(onError).toHaveBeenCalledOnce();
    expect(onError).toHaveBeenCalledWith(
      "Agent 连接失败或响应中断，请稍后重试",
    );
    expect(onFinished).not.toHaveBeenCalled();
    expect(onText).not.toHaveBeenCalled();
  });
});
