import { describe, expect, it } from "vitest";
import { agentAguiInvocationUrl } from "./agentInvocationUrl";

describe("Agent AG-UI invocation address", () => {
  const base = "https://example.com/agents/agent-1/default";

  it("adds the managed Harness route to the service entry", () => {
    expect(agentAguiInvocationUrl(`${base}/`, { type: "ManagedAgent" })).toBe(
      `${base}/ag-ui/agent`,
    );
  });

  it("uses a custom image's declared AG-UI path rather than assuming the default", () => {
    expect(
      agentAguiInvocationUrl(base, {
        type: "CustomAgent",
        protocol: [
          {
            type: "chat-completions",
            paths: [{ name: "/openai/v1/chat/completions" }],
          },
          { type: "agui", paths: [{ name: "/custom/chat" }] },
        ],
      }),
    ).toBe(`${base}/custom/chat`);
  });

  it("uses the default route when AG-UI is declared without explicit paths", () => {
    expect(
      agentAguiInvocationUrl(base, {
        type: "CustomAgent",
        protocol: [{ type: "agui" }],
      }),
    ).toBe(`${base}/ag-ui/agent`);
  });

  it("does not invent AG-UI support for an Agent that only declares another protocol", () => {
    expect(
      agentAguiInvocationUrl(base, {
        type: "CustomAgent",
        protocol: [{ type: "chat-completions" }],
      }),
    ).toBeUndefined();
  });

  it("uses the first nonempty path like the backend and does not duplicate a complete URL", () => {
    const agent = {
      type: "CustomAgent" as const,
      protocol: [
        {
          type: "AGUI",
          paths: [{ name: "" }, { name: "/chat" }, { name: "/other" }],
        },
      ],
    };
    expect(agentAguiInvocationUrl(base, agent)).toBe(`${base}/chat`);
    expect(agentAguiInvocationUrl(`${base}/chat/`, agent)).toBe(`${base}/chat`);
  });

  it("does not generate URLs for an empty service entry or external Agent", () => {
    expect(
      agentAguiInvocationUrl(" ", { type: "ManagedAgent" }),
    ).toBeUndefined();
    expect(
      agentAguiInvocationUrl(base, { type: "ExternalAgent" }),
    ).toBeUndefined();
  });
});
