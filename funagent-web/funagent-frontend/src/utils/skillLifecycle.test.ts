import { describe, expect, it } from "vitest";
import {
  initialSkillVersion,
  skillImportBody,
  skillImportProblem,
} from "./skillLifecycle";

describe("Skill lifecycle", () => {
  it("opens the editable HEAD before a published version", () => {
    expect(
      initialSkillVersion({
        versions: [
          { version: "1.0.0", status: "online" },
          { version: "HEAD", status: "draft" },
        ],
      }),
    ).toBe("HEAD");
    expect(
      initialSkillVersion({
        versions: [
          { version: "1.0.1", status: "offline" },
          { version: "1.0.0", status: "online" },
        ],
      }),
    ).toBe("1.0.0");
  });

  it("never sends a release target while overwriting HEAD", () => {
    const body = skillImportBody(
      "archive.zip",
      {
        skillName: "example",
        draftMode: "HEAD",
        precheckCode: "DRAFT_EXISTS",
        targetVersion: "2.0.0",
      },
      " update ",
    );
    expect(body).toEqual({
      ossObjectName: "archive.zip",
      overwrite: true,
      commitMsg: "update",
    });
    expect(body).not.toHaveProperty("targetVersion");
  });

  it("uses the server-adjusted concrete version, but never sends HEAD as a target", () => {
    expect(
      skillImportBody(
        "archive.zip",
        {
          skillName: "example",
          precheckCode: "VERSION_ADJUSTED",
          targetVersion: "1.0.2",
        },
        "",
      ),
    ).toMatchObject({ targetVersion: "1.0.2", overwrite: false });
    expect(
      skillImportBody(
        "archive.zip",
        { skillName: "example", precheckCode: "READY", targetVersion: "HEAD" },
        "",
      ),
    ).not.toHaveProperty("targetVersion");
  });

  it("blocks batch archives and updates of a different Skill", () => {
    expect(skillImportProblem([])).toBeTruthy();
    expect(
      skillImportProblem([{ skillName: "a" }, { skillName: "b" }]),
    ).toBeTruthy();
    expect(
      skillImportProblem([{ skillName: "b", precheckCode: "READY" }], "a"),
    ).toContain("a");
  });

  it.each([
    "REVIEWING_EXISTS",
    "INVALID_SKILL",
    "NOT_A_SKILL",
    "FORBIDDEN",
    undefined,
  ])(
    "does not import a blocked or unknown precheck result: %s",
    (precheckCode) => {
      const item = { skillName: "example", precheckCode };
      expect(skillImportProblem([item])).toBeTruthy();
      expect(() => skillImportBody("archive.zip", item, "")).toThrow();
    },
  );
});
