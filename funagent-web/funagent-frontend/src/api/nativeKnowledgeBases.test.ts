import { beforeEach, describe, expect, it, vi } from "vitest";
import { ApiError, postFormData, request } from "./client";
import * as api from "./nativeKnowledgeBases";

vi.mock("./client", async (importOriginal) => ({
  ...(await importOriginal<typeof import("./client")>()),
  request: vi.fn(),
  postFormData: vi.fn(),
}));
const mocked = vi.mocked(request);
const multipart = vi.mocked(postFormData);
const w = "ws /1",
  k = "kb /2",
  a = "asset /3",
  s = "source /4";
const root = "/developer/workspaces/ws%20%2F1/knowledge-bases";
const kb = `${root}/kb%20%2F2`;
const asset = `${kb}/assets/asset%20%2F3`;
const source = `${kb}/sources/source%20%2F4`;
const routes: Array<
  [string, () => Promise<unknown>, string, string, unknown?]
> = [
  [
    "list knowledge bases",
    () => api.listKnowledgeBases(w, { maxResults: 20, nextToken: "next /" }),
    `${root}?maxResults=20&nextToken=next+%2F`,
    "GET",
  ],
  [
    "create knowledge base",
    () => api.createKnowledgeBase(w, { name: "库" }, "create /"),
    `${root}?clientToken=create+%2F`,
    "POST",
    { name: "库" },
  ],
  ["get knowledge base", () => api.getKnowledgeBase(w, k), kb, "GET"],
  [
    "clear description",
    () => api.updateKnowledgeBase(w, k, { description: null }),
    kb,
    "PATCH",
    { description: null },
  ],
  ["delete knowledge base", () => api.deleteKnowledgeBase(w, k), kb, "DELETE"],
  [
    "begin upload",
    () => api.beginAssetUpload(w, k, { fileName: "资料.txt" }, "upload /"),
    `${kb}/assets/begin-upload?clientToken=upload+%2F`,
    "POST",
    { fileName: "资料.txt" },
  ],
  [
    "complete upload",
    () => api.completeAssetUpload(w, k, a, { uploadId: "upload" }),
    `${asset}/complete-upload`,
    "POST",
    { uploadId: "upload" },
  ],
  [
    "list assets",
    () =>
      api.listAssets(w, k, {
        fileNamePrefix: "资料",
        status: "FAILED",
        maxResults: 20,
      }),
    `${kb}/assets?fileNamePrefix=%E8%B5%84%E6%96%99&status=FAILED&maxResults=20`,
    "GET",
  ],
  ["get asset", () => api.getAsset(w, k, a), asset, "GET"],
  [
    "disable asset",
    () => api.updateAsset(w, k, a, { enabled: false }),
    asset,
    "PATCH",
    { enabled: false },
  ],
  ["delete asset", () => api.deleteAsset(w, k, a), asset, "DELETE"],
  [
    "download URL",
    () => api.getAssetDownloadUrl(w, k, a),
    `${asset}/download-url`,
    "GET",
  ],
  [
    "list disabled chunks",
    () => api.listChunks(w, k, { assetId: a, enabled: false }),
    `${kb}/chunks?assetId=asset+%2F3&enabled=false`,
    "GET",
  ],
  ["get chunk", () => api.getChunk(w, k, a, 3), `${asset}/chunks/3`, "GET"],
  [
    "edit chunk with client token",
    () =>
      api.updateChunk(
        w,
        k,
        a,
        3,
        { chunkToken: "opaque", content: "正文" },
        "edit /",
      ),
    `${asset}/chunks/3?clientToken=edit+%2F`,
    "PATCH",
    { chunkToken: "opaque", content: "正文" },
  ],
  [
    "batch chunks",
    () =>
      api.updateChunks(w, k, a, {
        chunks: [{ chunkSeq: 1, chunkToken: "v1", enabled: false }],
      }),
    `${asset}/chunks`,
    "PATCH",
    { chunks: [{ chunkSeq: 1, chunkToken: "v1", enabled: false }] },
  ],
  [
    "search",
    () => api.searchKnowledgeBase(w, k, { query: "问题", rerank: false }),
    `${kb}/search`,
    "POST",
    { query: "问题", rerank: false },
  ],
  [
    "create source",
    () =>
      api.createKnowledgeBaseSource(w, k, {
        eventStreamingName: "oss",
        roleName: "default",
      }),
    `${kb}/sources`,
    "POST",
    { eventStreamingName: "oss", roleName: "default" },
  ],
  [
    "list sources",
    () =>
      api.listKnowledgeBaseSources(w, k, { maxResults: 20, nextToken: "next" }),
    `${kb}/sources?maxResults=20&nextToken=next`,
    "GET",
  ],
  ["get source", () => api.getKnowledgeBaseSource(w, k, s), source, "GET"],
  [
    "update source",
    () => api.updateKnowledgeBaseSource(w, k, s, { description: "新描述" }),
    source,
    "PUT",
    { description: "新描述" },
  ],
  [
    "start source",
    () => api.startKnowledgeBaseSource(w, k, s),
    `${source}/start`,
    "POST",
  ],
  [
    "pause source",
    () => api.pauseKnowledgeBaseSource(w, k, s),
    `${source}/pause`,
    "POST",
  ],
  [
    "delete source",
    () => api.deleteKnowledgeBaseSource(w, k, s),
    source,
    "DELETE",
  ],
];

beforeEach(() => {
  mocked.mockReset();
  multipart.mockReset();
  vi.unstubAllGlobals();
});
describe("native knowledge-base API contract", () => {
  it.each(routes)("%s", async (_name, action, path, method, body) => {
    const data = { status: "Active", knowledgeBaseId: "kb" };
    mocked.mockResolvedValueOnce({ successResponse: true, data });
    await expect(action()).resolves.toEqual(data);
    expect(mocked).toHaveBeenCalledTimes(1);
    expect(mocked).toHaveBeenCalledWith(path, {
      method,
      body,
      signal: undefined,
    });
  });
  it.each([
    () => api.updateKnowledgeBaseSource(w, k, s, {}),
    () => api.startKnowledgeBaseSource(w, k, s),
    () => api.pauseKnowledgeBaseSource(w, k, s),
    () => api.deleteKnowledgeBaseSource(w, k, s),
  ])(
    "accepts an empty success response for source mutations",
    async (action) => {
      mocked.mockResolvedValueOnce(undefined);
      await expect(action()).resolves.toBeUndefined();
    },
  );
  it("preserves upstream HTTP 200 business failure details", async () => {
    mocked.mockResolvedValueOnce({
      successResponse: false,
      code: "SourceDenied",
      message: "原始下游错误",
      requestId: "req1",
    });
    await expect(api.startKnowledgeBaseSource(w, k, s)).rejects.toMatchObject({
      message: "原始下游错误",
      details: { code: "SourceDenied", requestId: "req1" },
    });
  });
  it("keeps the next cursor on an empty authorized page", async () => {
    mocked.mockResolvedValueOnce({ data: { items: [], nextToken: "next" } });
    await expect(api.listKnowledgeBases(w)).resolves.toEqual({
      items: [],
      nextToken: "next",
    });
  });
  it("keeps DeleteFailed and its lastError for the UI", async () => {
    const result = {
      status: "DeleteFailed",
      lastError: { code: "Locked", message: "原始删除错误" },
    };
    mocked.mockResolvedValueOnce({ data: result });
    await expect(api.deleteKnowledgeBase(w, k)).resolves.toEqual(result);
  });
});

describe("server file upload", () => {
  const file = new File(["test content"], "文档.md", {
    type: "application/octet-stream",
  });
  it("posts the file and JSON parameters only to FunAgent and lets AgentCore determine MIME", async () => {
    const result = { assetId: a, status: "PROCESSING" };
    multipart.mockResolvedValueOnce({ data: result });
    const fetchMock = vi.fn();
    vi.stubGlobal("fetch", fetchMock);
    const signal = new AbortController().signal;
    await expect(
      api.uploadKnowledgeFile(
        w,
        k,
        file,
        "token +/",
        { metadata: [{ key: "category", value: "docs" }] },
        signal,
      ),
    ).resolves.toEqual(result);
    expect(multipart).toHaveBeenCalledTimes(1);
    const [path, form, options] = multipart.mock.calls[0];
    expect(path).toBe(`${kb}/assets/upload?clientToken=token+%2B%2F`);
    expect(form.get("file")).toBe(file);
    expect(JSON.parse(await (form.get("params") as Blob).text())).toEqual({
      fileName: file.name,
      metadata: [{ key: "category", value: "docs" }],
    });
    expect((form.get("params") as Blob).type).toBe("application/json");
    expect(options).toEqual({ signal });
    expect(fetchMock).not.toHaveBeenCalled();
    expect(mocked).not.toHaveBeenCalled();
  });
  it("retains the asset ID and overwrite flag when replacing a document", async () => {
    multipart.mockResolvedValueOnce({ data: { status: "PROCESSING" } });
    await api.uploadKnowledgeFile(w, k, file, "replacement-token", {
      assetId: a,
      overwrite: true,
    });
    const form = multipart.mock.calls[0][1];
    expect(JSON.parse(await (form.get("params") as Blob).text())).toEqual({
      fileName: file.name,
      assetId: a,
      overwrite: true,
    });
  });
  it("preserves OSS error code, complete response body and request ID", async () => {
    const message =
      "<Error><Code>AccessDenied</Code><Message>original OSS detail</Message></Error>";
    multipart.mockRejectedValueOnce(
      new ApiError(message, { code: "AccessDenied", requestId: "oss-request" }),
    );
    await expect(
      api.uploadKnowledgeFile(w, k, file, "token"),
    ).rejects.toMatchObject({
      message,
      details: { code: "AccessDenied", requestId: "oss-request" },
    });
  });
  it("surfaces an HTTP 200 business failure from the upload endpoint", async () => {
    multipart.mockResolvedValueOnce({
      successResponse: false,
      code: "Original.Error",
      message: "原始错误",
      requestId: "req",
    });
    await expect(
      api.uploadKnowledgeFile(w, k, file, "token"),
    ).rejects.toMatchObject({
      message: "原始错误",
      details: { code: "Original.Error", requestId: "req" },
    });
  });
  it.each(["PROCESSING", "COMPLETED", "FAILED"])(
    "returns %s and keeps its server details",
    async (status) => {
      const result = {
        status,
        lastError: { code: "ParserError", message: "original parser detail" },
      };
      multipart.mockResolvedValueOnce({ data: result });
      await expect(
        api.uploadKnowledgeFile(w, k, file, "same-token"),
      ).resolves.toEqual(result);
      expect(mocked).not.toHaveBeenCalled();
    },
  );
});
