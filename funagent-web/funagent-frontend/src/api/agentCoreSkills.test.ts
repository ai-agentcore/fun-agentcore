import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { File } from "node:buffer";
import { ApiError, postFormData, request } from "./client";
import { prepareAgentCoreSkillImport } from "./agentCoreSkills";

vi.mock("./client", async (original) => ({
  ...(await original<typeof import("./client")>()),
  request: vi.fn(),
  postFormData: vi.fn(),
}));
const multipart = vi.mocked(postFormData);
const file = (name = "skill.zip", contents = "test-archive") =>
  new File([contents], name, {
    type: "application/zip",
  }) as unknown as globalThis.File;

describe("Skill server archive upload", () => {
  beforeEach(() => {
    multipart.mockReset();
    vi.mocked(request).mockReset();
  });
  afterEach(() => vi.unstubAllGlobals());

  it("sends only multipart to FunAgent, preserves precheck details and never calls OSS from the browser", async () => {
    const result = {
      ossObjectName: "object/skill.zip",
      items: [
        {
          skillName: "example",
          precheckCode: "DRAFT_EXISTS",
          targetVersion: "1.0.0",
        },
      ],
    };
    multipart.mockResolvedValueOnce({ data: result });
    const fetchMock = vi.fn();
    vi.stubGlobal("fetch", fetchMock);
    const archive = file();
    const signal = new AbortController().signal;
    await expect(
      prepareAgentCoreSkillImport("ws /1", archive, signal),
    ).resolves.toEqual(result);
    const [path, form, options] = multipart.mock.calls[0];
    expect(path).toBe("/developer/workspaces/ws%20%2F1/skill-actions/upload");
    expect(form.get("file")).toBe(archive);
    expect(options).toEqual({ signal });
    expect(fetchMock).not.toHaveBeenCalled();
    expect(request).not.toHaveBeenCalled();
    expect(multipart).toHaveBeenCalledTimes(1);
  });

  it("preserves the complete OSS error body, code and request ID", async () => {
    const xml =
      "<Error><Code>AccessDenied</Code><Message>original OSS error</Message></Error>";
    const error = new ApiError(xml, {
      code: "AccessDenied",
      requestId: "oss-request",
    });
    multipart.mockRejectedValueOnce(error);
    await expect(prepareAgentCoreSkillImport("ws", file())).rejects.toBe(error);
    expect(request).not.toHaveBeenCalled();
  });

  it("keeps a business failure returned with HTTP 200", async () => {
    multipart.mockResolvedValueOnce({
      successResponse: false,
      code: "Original.Precheck.Error",
      message: "original precheck detail",
      requestId: "precheck-request",
    });
    await expect(
      prepareAgentCoreSkillImport("ws", file()),
    ).rejects.toMatchObject({
      message: "original precheck detail",
      details: {
        code: "Original.Precheck.Error",
        requestId: "precheck-request",
      },
    });
  });

  it.each([
    ["skill.txt", "content"],
    ["skill.zip", ""],
  ])(
    "rejects invalid archive %s before requesting any upload",
    async (name, contents) => {
      await expect(
        prepareAgentCoreSkillImport("ws", file(name, contents)),
      ).rejects.toThrow("非空的 ZIP");
      expect(multipart).not.toHaveBeenCalled();
    },
  );

  it("keeps server file-size errors", async () => {
    multipart.mockRejectedValueOnce(
      new ApiError("代码包超过大小限制（31457280）", {
        code: "INVALID_PARAMETER",
      }),
    );
    await expect(prepareAgentCoreSkillImport("ws", file())).rejects.toThrow(
      "大小限制",
    );
  });

  it("does not turn cancellation into a successful upload", async () => {
    const error = new Error("aborted");
    error.name = "AbortError";
    multipart.mockRejectedValueOnce(error);
    await expect(prepareAgentCoreSkillImport("ws", file())).rejects.toBe(error);
    expect(request).not.toHaveBeenCalled();
  });
});
