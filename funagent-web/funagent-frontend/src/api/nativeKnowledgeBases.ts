import { ApiError, postFormData, request } from "./client";
import type { AgentCorePageResult, ApiResponse } from "./dto/funagent";
import type {
  AssetResult,
  AssetDownloadUrlResult,
  BeginAssetUploadParam,
  BeginAssetUploadResult,
  CompleteAssetUploadParam,
  CreateKnowledgeBaseParam,
  UpdateKnowledgeBaseParam,
  KnowledgeBaseResult,
  ListKnowledgeBasesParam,
  ListAssetsParam,
  ListChunksParam,
  UpdateAssetParam,
  ChunkResult,
  UpdateChunkParam,
  UpdateChunksParam,
  UpdateChunksResult,
  SearchKnowledgeBaseParam,
  SearchKnowledgeBaseResult,
  CreateKnowledgeBaseSourceParam,
  CreateKnowledgeBaseSourceResult,
  UpdateKnowledgeBaseSourceParam,
  KnowledgeBaseSourceResult,
  ListKnowledgeBaseSourcesParam,
} from "./dto/knowledgeBase";

function base(workspaceId: string, id?: string): string {
  return `/developer/workspaces/${encodeURIComponent(workspaceId)}/knowledge-bases${id ? `/${encodeURIComponent(id)}` : ""}`;
}

function query(values: object): string {
  const params = new URLSearchParams();
  Object.entries(values).forEach(([key, value]) => {
    if (value !== undefined && value !== "") params.set(key, String(value));
  });
  return params.size ? `?${params}` : "";
}

async function call<T>(
  path: string,
  method = "GET",
  body?: unknown,
  signal?: AbortSignal,
): Promise<T> {
  const raw = await request<ApiResponse<T>>(path, { method, body, signal });
  if (raw?.successResponse === false) {
    throw new ApiError(raw.message || raw.code, {
      code: raw.code,
      requestId: raw.requestId,
    });
  }
  return raw?.data as T;
}

const assetPath = (w: string, k: string, a: string) =>
  `${base(w, k)}/assets/${encodeURIComponent(a)}`;
const sourcePath = (w: string, k: string, name?: string) =>
  `${base(w, k)}/sources${name ? `/${encodeURIComponent(name)}` : ""}`;

export const listKnowledgeBases = (
  w: string,
  params: ListKnowledgeBasesParam = {},
) =>
  call<AgentCorePageResult<KnowledgeBaseResult>>(`${base(w)}${query(params)}`);
export const createKnowledgeBase = (
  w: string,
  body: CreateKnowledgeBaseParam,
  clientToken: string,
) =>
  call<KnowledgeBaseResult>(
    `${base(w)}${query({ clientToken })}`,
    "POST",
    body,
  );
export const getKnowledgeBase = (w: string, k: string) =>
  call<KnowledgeBaseResult>(base(w, k));
export const updateKnowledgeBase = (
  w: string,
  k: string,
  body: UpdateKnowledgeBaseParam,
) => call<KnowledgeBaseResult>(base(w, k), "PATCH", body);
export const deleteKnowledgeBase = (w: string, k: string) =>
  call<KnowledgeBaseResult>(base(w, k), "DELETE");
export const listAssets = (
  w: string,
  k: string,
  params: ListAssetsParam = {},
) =>
  call<AgentCorePageResult<AssetResult>>(
    `${base(w, k)}/assets${query(params)}`,
  );
export const getAsset = (w: string, k: string, a: string) =>
  call<AssetResult>(assetPath(w, k, a));
export const updateAsset = (
  w: string,
  k: string,
  a: string,
  body: UpdateAssetParam,
) => call<AssetResult>(assetPath(w, k, a), "PATCH", body);
export const deleteAsset = (w: string, k: string, a: string) =>
  call<AssetResult>(assetPath(w, k, a), "DELETE");
export const getAssetDownloadUrl = (w: string, k: string, a: string) =>
  call<AssetDownloadUrlResult>(`${assetPath(w, k, a)}/download-url`);
export const beginAssetUpload = (
  w: string,
  k: string,
  body: BeginAssetUploadParam,
  clientToken: string,
  signal?: AbortSignal,
) =>
  call<BeginAssetUploadResult>(
    `${base(w, k)}/assets/begin-upload${query({ clientToken })}`,
    "POST",
    body,
    signal,
  );
export const completeAssetUpload = (
  w: string,
  k: string,
  a: string,
  body: CompleteAssetUploadParam,
  signal?: AbortSignal,
) =>
  call<AssetResult>(
    `${assetPath(w, k, a)}/complete-upload`,
    "POST",
    body,
    signal,
  );
export const listChunks = (
  w: string,
  k: string,
  params: ListChunksParam = {},
) =>
  call<AgentCorePageResult<ChunkResult>>(
    `${base(w, k)}/chunks${query(params)}`,
  );
export const getChunk = (w: string, k: string, a: string, seq: number) =>
  call<ChunkResult>(`${assetPath(w, k, a)}/chunks/${seq}`);
export const updateChunk = (
  w: string,
  k: string,
  a: string,
  seq: number,
  body: UpdateChunkParam,
  clientToken?: string,
) =>
  call<UpdateChunksResult>(
    `${assetPath(w, k, a)}/chunks/${seq}${query({ clientToken })}`,
    "PATCH",
    body,
  );
export const updateChunks = (
  w: string,
  k: string,
  a: string,
  body: UpdateChunksParam,
) => call<UpdateChunksResult>(`${assetPath(w, k, a)}/chunks`, "PATCH", body);
export const searchKnowledgeBase = (
  w: string,
  k: string,
  body: SearchKnowledgeBaseParam,
) => call<SearchKnowledgeBaseResult>(`${base(w, k)}/search`, "POST", body);
export const listKnowledgeBaseSources = (
  w: string,
  k: string,
  params: ListKnowledgeBaseSourcesParam = {},
) =>
  call<AgentCorePageResult<KnowledgeBaseSourceResult>>(
    `${sourcePath(w, k)}${query(params)}`,
  );
export const createKnowledgeBaseSource = (
  w: string,
  k: string,
  body: CreateKnowledgeBaseSourceParam,
) => call<CreateKnowledgeBaseSourceResult>(sourcePath(w, k), "POST", body);
export const getKnowledgeBaseSource = (w: string, k: string, name: string) =>
  call<KnowledgeBaseSourceResult>(sourcePath(w, k, name));
export const updateKnowledgeBaseSource = (
  w: string,
  k: string,
  name: string,
  body: UpdateKnowledgeBaseSourceParam,
) => call<void>(sourcePath(w, k, name), "PUT", body);
export const startKnowledgeBaseSource = (w: string, k: string, name: string) =>
  call<void>(`${sourcePath(w, k, name)}/start`, "POST");
export const pauseKnowledgeBaseSource = (w: string, k: string, name: string) =>
  call<void>(`${sourcePath(w, k, name)}/pause`, "POST");
export const deleteKnowledgeBaseSource = (w: string, k: string, name: string) =>
  call<void>(sourcePath(w, k, name), "DELETE");

/** FunAgent performs the signed OSS transfer and confirms the asset on the server. */
export async function uploadKnowledgeFile(
  w: string,
  k: string,
  file: File,
  clientToken: string,
  params: Pick<
    BeginAssetUploadParam,
    "assetId" | "overwrite" | "metadata"
  > = {},
  signal?: AbortSignal,
): Promise<AssetResult> {
  const form = new FormData();
  form.append("file", file);
  form.append(
    "params",
    new Blob([JSON.stringify({ ...params, fileName: file.name })], {
      type: "application/json",
    }),
  );
  const raw = await postFormData<ApiResponse<AssetResult>>(
    `${base(w, k)}/assets/upload${query({ clientToken })}`,
    form,
    { signal },
  );
  if (raw.successResponse === false)
    throw new ApiError(raw.message || raw.code, {
      code: raw.code,
      requestId: raw.requestId,
    });
  return raw.data as AssetResult;
}
