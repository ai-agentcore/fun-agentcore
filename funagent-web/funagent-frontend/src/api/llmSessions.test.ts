import { afterEach, describe, expect, it, vi } from "vitest";
import { streamLlmSessionChat } from "./llmSessions";

vi.mock("../config/developerSession", () => ({
  getDeveloperBearerTokenIfPresent: () => null,
}));

describe("conversation prompt variable overrides", () => {
  afterEach(() => vi.unstubAllGlobals());

  it("sends per-run values to the FunAgent proxy without modifying messages", async () => {
    vi.stubGlobal("__API_BASE_URL__", "http://localhost/api");
    const fetchMock = vi
      .fn()
      .mockResolvedValue(new Response('data: {"type":"RUN_FINISHED"}\n\n'));
    vi.stubGlobal("fetch", fetchMock);
    const messages = [{ role: "user" as const, content: "hello" }];
    await streamLlmSessionChat(
      "ws/1",
      "session/1",
      {
        agentId: "agent-1",
        runId: "run-1",
        messages,
        promptVariables: { topic: "产品设计", empty: "" },
      },
      new AbortController().signal,
      {},
    );
    const [url, init] = fetchMock.mock.calls[0];
    expect(url).toContain("workspaces/ws%2F1/llm-sessions/session%2F1/chat");
    expect(init.credentials).toBe("include");
    expect(JSON.parse(init.body)).toEqual({
      agentId: "agent-1",
      runId: "run-1",
      messages,
      promptVariables: { topic: "产品设计", empty: "" },
    });
  });
});
