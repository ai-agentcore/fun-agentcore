import { describe, expect, it } from "vitest";
import { buildAgentIntegrationExampleCurl } from "./agentIntegrationExample";

describe("Agent AG-UI integration example", () => {
  it("uses the resolved protocol URL and a complete AG-UI request", () => {
    const example = buildAgentIntegrationExampleCurl(
      "https://example.com/custom/chat",
      "thread-1",
      "run-1",
    );
    expect(example).toContain(
      "curl --no-buffer 'https://example.com/custom/chat' -X POST",
    );
    expect(example).toContain("'Accept: text/event-stream'");
    expect(example).toContain("'X-AgentCore-Session-ID: thread-1'");
    const body = JSON.parse(example.slice(example.indexOf("-d '") + 4, -1));
    expect(body).toEqual({
      threadId: "thread-1",
      runId: "run-1",
      messages: [
        {
          id: "message-1",
          role: "user",
          content: "写一段代码,查询现在是几点?",
        },
      ],
      tools: [],
      context: [],
      state: {},
      forwardedProps: {},
    });
    expect(example).not.toContain("openai");
    expect(example).not.toContain("api-key");
  });

  it("matches a configured session header", () => {
    const example = buildAgentIntegrationExampleCurl(
      "https://example.com/ag-ui/agent",
      "thread-1",
      "run-2",
      "X-Custom-Session",
    );
    expect(example).toContain("'X-Custom-Session: thread-1'");
    expect(example).not.toContain("X-AgentCore-Session-ID");
  });

  it("quotes a shell argument containing an apostrophe", () => {
    expect(
      buildAgentIntegrationExampleCurl(
        "https://example.com/ag-ui/agent",
        "thread's",
        "run-3",
      ),
    ).toContain("thread'\\''s");
  });
});
