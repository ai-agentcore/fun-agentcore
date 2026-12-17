export interface AgentCoreChatStreamCallbacks {
  onText?: (content: string) => void;
  onError?: (message: string) => void;
  onFinished?: () => void;
}

interface AguiEvent {
  type?: string;
  delta?: string;
  message?: string;
  error?: string | boolean;
}

export function createAgentCoreChatStreamParser(
  callbacks: AgentCoreChatStreamCallbacks,
) {
  let lineBuffer = "";
  let frameLines: string[] = [];
  let content = "";
  let terminal = false;

  const emitFrame = () => {
    if (frameLines.length === 0 || terminal) {
      frameLines = [];
      return;
    }
    let eventName = "";
    const dataLines: string[] = [];
    frameLines.forEach((line) => {
      if (line.startsWith("event:")) eventName = line.slice(6).trim();
      if (line.startsWith("data:")) dataLines.push(line.slice(5).trimStart());
    });
    frameLines = [];
    if (dataLines.length === 0) return;

    let event: AguiEvent;
    try {
      event = JSON.parse(dataLines.join("\n")) as AguiEvent;
    } catch {
      return;
    }
    const type = eventName || event.type || "";
    if (type === "TEXT_MESSAGE_CONTENT" && event.delta) {
      content += event.delta;
      callbacks.onText?.(content);
      return;
    }
    if (type === "RUN_ERROR") {
      terminal = true;
      callbacks.onError?.(
        event.message ||
          (typeof event.error === "string" ? event.error : "") ||
          "Agent 运行失败",
      );
      return;
    }
    if (type === "RUN_FINISHED") {
      terminal = true;
      callbacks.onFinished?.();
    }
  };

  const consumeLines = () => {
    let newlineIndex = lineBuffer.indexOf("\n");
    while (newlineIndex >= 0) {
      let line = lineBuffer.slice(0, newlineIndex);
      lineBuffer = lineBuffer.slice(newlineIndex + 1);
      if (line.endsWith("\r")) line = line.slice(0, -1);
      if (line === "") emitFrame();
      else if (!line.startsWith(":")) frameLines.push(line);
      newlineIndex = lineBuffer.indexOf("\n");
    }
  };

  return {
    push(chunk: string) {
      if (terminal) return;
      lineBuffer += chunk;
      consumeLines();
    },
    finish() {
      if (terminal) return;
      if (lineBuffer) {
        frameLines.push(
          lineBuffer.endsWith("\r") ? lineBuffer.slice(0, -1) : lineBuffer,
        );
        lineBuffer = "";
      }
      emitFrame();
      if (!terminal) {
        terminal = true;
        callbacks.onError?.("Agent 响应意外中断，请重试");
      }
    },
  };
}
