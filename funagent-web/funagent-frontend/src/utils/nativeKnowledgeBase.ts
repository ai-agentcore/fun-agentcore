import { ApiError } from "../api/client";
import type {
  CreateKnowledgeBaseSourceParam,
  KnowledgeBaseSourceResult,
  UpdateChunksResult,
  CreateKnowledgeBaseParamSearchConfiguration,
  SearchKnowledgeBaseParam,
} from "../api/dto/knowledgeBase";

export const KNOWLEDGE_SOURCE_DEFAULT_ROLE =
  "AliyunAgentCoreKnowledgeBaseDefaultRole";
export function buildKnowledgeSearch(
  query: string,
  config: CreateKnowledgeBaseParamSearchConfiguration,
  metadataFilter?: string,
): SearchKnowledgeBaseParam {
  return {
    query: query.trim(),
    mode: config.mode,
    topK: config.topK,
    rerank: config.rerankEnabled,
    ...(config.rerankEnabled ? { rerankModel: config.rerankModel } : {}),
    ...(config.mode === "HYBRID"
      ? {
          rankAlgorithm: config.rankAlgorithm,
          ...(config.rankAlgorithm === "WEIGHTED"
            ? { vectorWeight: config.vectorWeight }
            : { rrfK: config.rrfK }),
        }
      : {}),
    ...(metadataFilter ? { metadataFilter } : {}),
  };
}
export function chunkWriteMessage(result: UpdateChunksResult): string {
  const failed =
    result.chunkUpdate?.results?.filter(
      (r) => r.status === "FAILED" || r.success === false,
    ) ?? [];
  if (
    failed.length ||
    result.chunkUpdate?.failedCount ||
    result.status === "FAILED"
  ) {
    throw new ApiError(
      failed.map((r) => `${r.chunkSeq}: ${r.failureReason}`).join("\n") ||
        result.lastError?.message ||
        result.status!,
      { code: result.lastError?.code },
    );
  }
  return result.chunkUpdate?.results?.some((r) => r.status === "ACCEPTED")
    ? "修改已受理，文档正在重新处理"
    : "分片已更新";
}

export interface KnowledgeSourceDraft {
  name: string;
  type: "OSS" | "FEISHU";
  description: string;
  bucketName: string;
  prefix: string;
  fileExtensions: string;
  appId: string;
  appSecret: string;
  knowledgeSpaceName: string;
}
export function sourceDraft(
  source?: KnowledgeBaseSourceResult,
): KnowledgeSourceDraft {
  const oss = source?.source?.sourceOSSParameters;
  const feishu = source?.source?.sourceFeiShuDocsParameters;
  return {
    name: source?.eventStreamingName ?? "",
    type: feishu ? "FEISHU" : "OSS",
    description: source?.description ?? "",
    bucketName: oss?.bucketName ?? "",
    prefix: oss?.prefix ?? "",
    fileExtensions: oss?.fileExtensions?.join(", ") ?? "",
    appId: feishu?.appId ?? "",
    appSecret: "",
    knowledgeSpaceName: feishu?.knowledgeSpaceName ?? "",
  };
}
export function buildKnowledgeSource(
  draft: KnowledgeSourceDraft,
  existing?: KnowledgeBaseSourceResult,
): CreateKnowledgeBaseSourceParam {
  // Preserve an existing source's cloud configuration; never replace its role while editing other fields.
  const roleName =
    existing?.sink?.sinkAgentCoreKnowledgeBaseParameters?.roleName ??
    KNOWLEDGE_SOURCE_DEFAULT_ROLE;
  const extensions = draft.fileExtensions
    .split(/[,，]/)
    .map((s) => s.trim())
    .filter(Boolean);
  return {
    eventStreamingName: draft.name.trim(),
    description: draft.description,
    roleName,
    filterPattern: existing?.filterPattern ?? "{}",
    runOptions: existing?.runOptions ?? { errorsTolerance: "NONE" },
    source:
      draft.type === "OSS"
        ? {
            sourceOSSParameters: {
              ...existing?.source?.sourceOSSParameters,
              bucketName: draft.bucketName.trim(),
              prefix: draft.prefix.trim(),
              roleName:
                existing?.source?.sourceOSSParameters?.roleName ?? roleName,
              loadMode: "single",
              loadFormat: "binary",
              fileExtensions: extensions,
            },
          }
        : {
            sourceFeiShuDocsParameters: {
              appId: draft.appId.trim(),
              knowledgeSpaceName: draft.knowledgeSpaceName.trim(),
              loadMode: "single",
              ...(draft.appSecret.trim()
                ? { appSecret: draft.appSecret.trim() }
                : {}),
            },
          },
  };
}
