import { describe, expect, it } from "vitest";
import { createElement } from "react";
import { renderToStaticMarkup } from "react-dom/server";
import {
  buildKnowledgeSearch,
  buildKnowledgeSource,
  chunkWriteMessage,
  KNOWLEDGE_SOURCE_DEFAULT_ROLE,
  sourceDraft,
} from "./nativeKnowledgeBase";
import { CursorPager } from "../components/knowledge/KnowledgeUi";
import type { KnowledgeBaseSourceResult } from "../api/dto/knowledgeBase";

describe("knowledge-base publication results", () => {
  it("does not treat ACCEPTED as published", () => {
    expect(
      chunkWriteMessage({
        status: "PENDING",
        chunkUpdate: {
          failedCount: 0,
          results: [{ chunkSeq: 1, status: "ACCEPTED" }],
        },
      }),
    ).toBe("修改已受理，文档正在重新处理");
  });
  it("surfaces nested per-chunk failures even on a completed batch", () => {
    expect(() =>
      chunkWriteMessage({
        status: "COMPLETED",
        chunkUpdate: {
          failedCount: 1,
          results: [
            { chunkSeq: 1, status: "SUCCEEDED", success: true },
            {
              chunkSeq: 2,
              status: "FAILED",
              success: false,
              failureReason: "stale chunk token",
            },
          ],
        },
      }),
    ).toThrow("2: stale chunk token");
  });
  it("retains the cloud error code and message for an asynchronous failure", () => {
    expect(() =>
      chunkWriteMessage({
        status: "FAILED",
        lastError: {
          code: "EmbeddingDenied",
          message: "downstream embedding failure",
        },
      }),
    ).toThrow("downstream embedding failure");
  });
});

describe("knowledge-base source forms", () => {
  it("uses the prepared role for both OSS reading and knowledge-base writing", () => {
    const body = buildKnowledgeSource({
      ...sourceDraft(),
      name: "oss-source",
      bucketName: "bucket",
      fileExtensions: "txt, pdf",
    });
    expect(body.roleName).toBe(KNOWLEDGE_SOURCE_DEFAULT_ROLE);
    expect(body.source?.sourceOSSParameters).toEqual({
      bucketName: "bucket",
      prefix: "",
      roleName: KNOWLEDGE_SOURCE_DEFAULT_ROLE,
      loadMode: "single",
      loadFormat: "binary",
      fileExtensions: ["txt", "pdf"],
    });
  });
  it("does not read back or replace a stored Feishu secret while editing", () => {
    const existing: KnowledgeBaseSourceResult = {
      eventStreamingName: "feishu",
      source: {
        sourceFeiShuDocsParameters: {
          appId: "app",
          appSecret: "cloud-secret",
          knowledgeSpaceName: "docs",
        },
      },
      sink: {
        sinkAgentCoreKnowledgeBaseParameters: { roleName: "existing-role" },
      },
      filterPattern: "{}",
      runOptions: { maximumTasks: 3 },
    };
    const draft = sourceDraft(existing);
    expect(draft.appSecret).toBe("");
    const body = buildKnowledgeSource(draft, existing);
    expect(body.source?.sourceFeiShuDocsParameters).not.toHaveProperty(
      "appSecret",
    );
    expect(body.roleName).toBe("existing-role");
    expect(body.runOptions).toEqual({ maximumTasks: 3 });
    expect(body.source).not.toHaveProperty("sourceOSSParameters");
  });
  it("allows explicit replacement of the Feishu secret", () => {
    const body = buildKnowledgeSource({
      ...sourceDraft(),
      type: "FEISHU",
      appSecret: "new-secret",
      appId: "app",
      knowledgeSpaceName: "docs",
    });
    expect(body.source?.sourceFeiShuDocsParameters?.appSecret).toBe(
      "new-secret",
    );
  });
});

describe("retrieval mode changes", () => {
  it.each(["KEYWORD", "VECTOR"])(
    "does not submit weighted hybrid options in %s mode",
    (mode) => {
      expect(
        buildKnowledgeSearch(" query ", {
          mode,
          rankAlgorithm: "WEIGHTED",
          vectorWeight: 0.8,
          rrfK: 60,
          topK: 10,
          rerankEnabled: false,
        }),
      ).toEqual({ query: "query", mode, topK: 10, rerank: false });
    },
  );
  it("sends the exact hybrid and rerank fields declared by FunAgent", () => {
    expect(
      buildKnowledgeSearch("query", {
        mode: "HYBRID",
        rankAlgorithm: "WEIGHTED",
        vectorWeight: 0,
        rrfK: 60,
        topK: 1,
        rerankEnabled: true,
        rerankModel: "qwen3-rerank",
      }),
    ).toEqual({
      query: "query",
      mode: "HYBRID",
      topK: 1,
      rankAlgorithm: "WEIGHTED",
      vectorWeight: 0,
      rerank: true,
      rerankModel: "qwen3-rerank",
    });
  });
});

it("allows the next cursor even if the authorized page contained no items", () => {
  const html = renderToStaticMarkup(
    createElement(CursorPager, {
      index: 0,
      hasNext: true,
      loading: false,
      onPrevious() {},
      onNext() {},
    }),
  );
  expect(html).toMatch(/<button[^>]*disabled=""[^>]*>上一页/);
  expect(html).toMatch(/<button(?![^>]* disabled=)[^>]*>下一页/);
});
