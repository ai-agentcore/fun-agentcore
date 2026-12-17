import { describe, expect, it, vi } from "vitest";
import {
  buildAgentSkillReferences,
  type AgentSkillReference,
} from "./agentSkillReferences";

describe("Agent Skill reference payloads", () => {
  it("uses the published latest label when both a release and HEAD exist", async () => {
    const loadDetail = vi.fn();
    await expect(
      buildAgentSkillReferences(
        ["published"],
        [
          {
            name: "published",
            labels: { latest: "1" },
            editingVersion: "HEAD",
          },
        ],
        loadDetail,
      ),
    ).resolves.toEqual([
      {
        name: "published",
        sourceType: "REFERENCE",
        versionSelector: { type: "LABEL", value: "latest" },
      },
    ]);
    expect(loadDetail).not.toHaveBeenCalled();
  });

  it("binds an unpublished HEAD-only Skill using its draft metadata", async () => {
    const loadDetail = vi.fn();
    await expect(
      buildAgentSkillReferences(
        ["draft"],
        [{ name: "draft", labels: {}, editingVersion: "HEAD" }],
        loadDetail,
      ),
    ).resolves.toEqual([
      {
        name: "draft",
        sourceType: "REFERENCE",
        versionSelector: { type: "LABEL", value: "HEAD" },
      },
    ]);
    expect(loadDetail).not.toHaveBeenCalled();
  });

  it("confirms the draft version in detail when list metadata does not identify a target", async () => {
    const loadDetail = vi
      .fn()
      .mockResolvedValue({ name: "draft", versions: [{ version: "HEAD" }] });
    const result = await buildAgentSkillReferences(
      ["draft", "draft"],
      [{ name: "draft" }],
      loadDetail,
    );
    expect(result).toEqual([
      {
        name: "draft",
        sourceType: "REFERENCE",
        versionSelector: { type: "LABEL", value: "HEAD" },
      },
    ]);
    expect(loadDetail).toHaveBeenCalledTimes(1);
    expect(loadDetail).toHaveBeenCalledWith("draft");
  });

  it("uses a published label returned by detail instead of guessing from editingVersion", async () => {
    const loadDetail = vi
      .fn()
      .mockResolvedValue({
        name: "released",
        labels: { latest: "2" },
        versions: [{ version: "2" }],
      });
    const [result] = await buildAgentSkillReferences(
      ["released"],
      [{ name: "released", editingVersion: "2" }],
      loadDetail,
    );
    expect(result.versionSelector).toEqual({ type: "LABEL", value: "latest" });
  });

  it("blocks a new binding without latest or HEAD and preserves read failures", async () => {
    await expect(
      buildAgentSkillReferences(
        ["missing"],
        [{ name: "missing" }],
        vi.fn().mockResolvedValue({ versions: [{ version: "1" }] }),
      ),
    ).rejects.toThrow("没有可用的 latest 或 HEAD");
    await expect(
      buildAgentSkillReferences(
        ["denied"],
        [],
        vi.fn().mockRejectedValue(new Error("permission denied")),
      ),
    ).rejects.toThrow("permission denied");
  });

  it("preserves explicit existing selectors and versions when editing unrelated fields", async () => {
    const existing: AgentSkillReference[] = [
      {
        name: "pinned",
        sourceType: "REFERENCE",
        version: "3",
        versionSelector: { type: "VERSION", value: "3" },
      },
      {
        name: "head",
        sourceType: "REFERENCE",
        versionSelector: { type: "LABEL", value: "HEAD" },
      },
      { name: "legacy", sourceType: "REFERENCE", version: "2" },
    ];
    const before = JSON.stringify(existing);
    const loadDetail = vi.fn();
    const result = await buildAgentSkillReferences(
      ["pinned", "head", "legacy"],
      [],
      loadDetail,
      existing,
    );
    expect(result).toEqual(existing);
    expect(JSON.stringify(existing)).toBe(before);
    expect(result[0].versionSelector).not.toBe(existing[0].versionSelector);
    expect(loadDetail).not.toHaveBeenCalled();
  });

  it("retains existing STATIC content bindings without converting them to references", async () => {
    const existing: AgentSkillReference[] = [
      { name: "embedded", sourceType: "STATIC", version: "1" },
    ];
    const loadDetail = vi.fn();
    const result = await buildAgentSkillReferences(
      ["embedded"],
      [],
      loadDetail,
      existing,
    );
    expect(result).toEqual([
      { name: "embedded", sourceType: "STATIC", version: "1" },
    ]);
    expect(result[0]).not.toHaveProperty("versionSelector");
    expect(loadDetail).not.toHaveBeenCalled();
  });

  it("only resolves newly added Skills while editing, and omits unselected old bindings", async () => {
    const result = await buildAgentSkillReferences(
      ["embedded", "new-draft"],
      [{ name: "new-draft", editingVersion: "HEAD" }],
      vi.fn(),
      [
        { name: "embedded", sourceType: "STATIC" },
        { name: "removed", sourceType: "REFERENCE", version: "1" },
      ],
    );
    expect(result).toEqual([
      { name: "embedded", sourceType: "STATIC" },
      {
        name: "new-draft",
        sourceType: "REFERENCE",
        versionSelector: { type: "LABEL", value: "HEAD" },
      },
    ]);
  });
});
