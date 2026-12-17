import { useCallback, useEffect, useState } from "react";
import {
  getWorkspaceDetail,
  type WorkspaceDetailResult,
} from "../api/workspaces";

interface State {
  scope: string | null;
  workspace: WorkspaceDetailResult | null;
  loading: boolean;
  error: string | null;
}

/** Fetch only the selected workspace's cloud details; local grants remain independent. */
export function useWorkspaceDetail(
  workspaceId: string | null | undefined,
  enabled = true,
) {
  const scope = enabled && workspaceId ? workspaceId : null;
  const [revision, setRevision] = useState(0);
  const [state, setState] = useState<State>({
    scope: null,
    workspace: null,
    loading: false,
    error: null,
  });

  useEffect(() => {
    let active = true;
    setState({ scope, workspace: null, loading: Boolean(scope), error: null });
    if (scope) {
      getWorkspaceDetail(scope).then(
        (workspace) => {
          if (active)
            setState({ scope, workspace, loading: false, error: null });
        },
        (reason: unknown) => {
          if (active)
            setState({
              scope,
              workspace: null,
              loading: false,
              error:
                reason instanceof Error
                  ? reason.message
                  : "读取工作空间详情失败",
            });
        },
      );
    }
    return () => {
      active = false;
    };
  }, [scope, revision]);

  const reload = useCallback(() => {
    setState((current) => ({ ...current, loading: true, error: null }));
    setRevision((current) => current + 1);
  }, []);

  // Scope changes are reflected immediately, even before effect cleanup and the next fetch.
  const current =
    state.scope === scope
      ? state
      : { workspace: null, loading: Boolean(scope), error: null };
  return { ...current, reload };
}
