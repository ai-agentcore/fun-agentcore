import { request } from "./client";
import type { ApiResponse, WorkspaceResult } from "./types";
import type { WorkspaceResult as WorkspaceDetailResult } from "./dto/agentcore/workspace/WorkspaceResult";
export type { WorkspaceResult as WorkspaceDetailResult } from "./dto/agentcore/workspace/WorkspaceResult";

interface WorkspaceGrantPayload {
  workspaceId?: string;
  workspaceName?: string;
  regionId?: string;
  status?: string;
  effective?: { accessMode?: "ALL" | "SELECTED" };
}

export async function listWorkspaces(): Promise<WorkspaceResult[]> {
  const response = await request<ApiResponse<WorkspaceGrantPayload[]>>(
    "/developer/workspaces",
    { method: "GET" },
  );
  if (!Array.isArray(response?.data)) return [];
  return response.data
    .map((workspace) => ({
      id: workspace.workspaceId ?? "",
      name: workspace.workspaceName ?? workspace.workspaceId ?? "",
      regionId: workspace.regionId,
      accessMode: workspace.effective?.accessMode,
      available:
        !workspace.status || workspace.status.toLowerCase() === "initialized",
    }))
    .filter((workspace) => workspace.id);
}

export async function getWorkspaceDetail(
  workspaceId: string,
): Promise<WorkspaceDetailResult> {
  const response = await request<ApiResponse<WorkspaceDetailResult>>(
    `/developer/workspaces/${encodeURIComponent(workspaceId)}`,
    { method: "GET" },
  );
  if (!response.data || response.data.workspaceId !== workspaceId) {
    throw new Error("工作空间详情响应无效，请刷新后重试");
  }
  return response.data;
}
