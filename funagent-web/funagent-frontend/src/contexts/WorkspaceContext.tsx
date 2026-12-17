import React, {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useState,
} from "react";
import { listWorkspaces } from "../api/workspaces";
import type { WorkspaceResult } from "../api/types";

const STORAGE_KEY = "funagent_current_workspace_id";

interface WorkspaceContextValue {
  workspaces: WorkspaceResult[];
  loading: boolean;
  loadWorkspaces: () => Promise<void>;
  currentWorkspaceId: string | null;
  setCurrentWorkspaceId: (id: string | null) => void;
}

const WorkspaceContext = createContext<WorkspaceContextValue | null>(null);

export const WorkspaceProvider: React.FC<{ children: React.ReactNode }> = ({
  children,
}) => {
  const [workspaces, setWorkspaces] = useState<WorkspaceResult[]>([]);
  const [loading, setLoading] = useState(true);
  const [currentWorkspaceId, setCurrentWorkspaceId] = useState<string | null>(
    () => localStorage.getItem(STORAGE_KEY),
  );

  const loadWorkspaces = useCallback(async () => {
    setLoading(true);
    try {
      setWorkspaces(await listWorkspaces());
    } catch {
      setWorkspaces([]);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void loadWorkspaces();
  }, [loadWorkspaces]);

  useEffect(() => {
    if (currentWorkspaceId) localStorage.setItem(STORAGE_KEY, currentWorkspaceId);
    else localStorage.removeItem(STORAGE_KEY);
  }, [currentWorkspaceId]);

  useEffect(() => {
    if (workspaces.length === 0) {
      if (!loading) setCurrentWorkspaceId(null);
      return;
    }
    const current = workspaces.find(
      (workspace) =>
        workspace.id === currentWorkspaceId && workspace.available !== false,
    );
    if (!current) {
      setCurrentWorkspaceId(
        workspaces.find((workspace) => workspace.available !== false)?.id ?? null,
      );
    }
  }, [currentWorkspaceId, loading, workspaces]);

  return (
    <WorkspaceContext.Provider
      value={{
        workspaces,
        loading,
        loadWorkspaces,
        currentWorkspaceId,
        setCurrentWorkspaceId,
      }}
    >
      {children}
    </WorkspaceContext.Provider>
  );
};

export function useWorkspace(): WorkspaceContextValue {
  const context = useContext(WorkspaceContext);
  if (!context) {
    throw new Error("useWorkspace must be used within WorkspaceProvider");
  }
  return context;
}
