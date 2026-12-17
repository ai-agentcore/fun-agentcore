interface WorkspaceDraft {
  enabled: boolean;
  accessMode: "ALL" | "SELECTED";
}

interface WorkspaceRow {
  id: string;
  name?: string | null;
}

/** Serialize only direct grants; display metadata must never prevent an ID-based authorization. */
export function buildWorkspaceGrantItems(
  draft: Record<string, WorkspaceDraft>,
  rows: readonly WorkspaceRow[],
) {
  const names = new Map(rows.map((row) => [row.id, row.name?.trim()]));
  return Object.entries(draft)
    .filter(([, value]) => value.enabled)
    .map(([workspaceId, value]) => ({
      workspaceId,
      workspaceName: names.get(workspaceId) || workspaceId,
      accessMode: value.accessMode,
    }));
}
