import React from "react";
import { Building2, Check, ChevronDown, RefreshCw } from "lucide-react";
import { Dropdown, DropdownDivider, DropdownItem } from "./ui/dropdown";
import { useWorkspace } from "../contexts/WorkspaceContext";

/**
 * AgentCore Workspace 切换器。
 * Workspace 的生命周期由 AgentCore 管理，FunAgent 这里只展示当前用户的有效授权。
 */
export const SpaceSelector: React.FC = () => {
  const {
    workspaces,
    loading,
    loadWorkspaces,
    currentWorkspaceId,
    setCurrentWorkspaceId,
  } = useWorkspace();

  const firstEnabled = workspaces.find((workspace) => workspace.available !== false);
  const currentWorkspace =
    workspaces.find((workspace) => workspace.id === currentWorkspaceId) ??
    firstEnabled ??
    workspaces[0];
  const displayName =
    currentWorkspace?.name ??
    (loading ? "工作空间加载中..." : "暂无工作空间权限");

  return (
    <Dropdown
      trigger={
        <div className="flex items-center space-x-2 rounded-md px-3 py-1.5 transition-colors hover:bg-muted">
          <Building2 className="h-4 w-4 text-muted-foreground" />
          <span className="max-w-[240px] truncate text-sm font-medium">
            {displayName}
          </span>
          <ChevronDown className="h-4 w-4 text-muted-foreground" />
        </div>
      }
    >
      <div className="min-w-[300px] py-1">
        <div className="px-3 pb-2 pt-1">
          <p className="text-xs font-medium text-foreground">工作空间</p>
          <p className="mt-0.5 text-[11px] leading-4 text-muted-foreground">
            每次操作都基于当前选中的工作空间
          </p>
        </div>

        {loading ? (
          <div className="px-3 py-3 text-sm text-muted-foreground">
            加载中...
          </div>
        ) : workspaces.length === 0 ? (
          <div className="px-3 py-3 text-sm text-muted-foreground">
            当前用户尚未获得工作空间权限
          </div>
        ) : (
          workspaces.map((workspace) => {
            const disabled = workspace.available === false;
            const selected = currentWorkspace?.id === workspace.id;
            return (
              <DropdownItem
                key={workspace.id}
                onClick={() => !disabled && setCurrentWorkspaceId(workspace.id)}
                icon={
                  selected ? (
                    <Check className="h-4 w-4 text-primary" />
                  ) : (
                    <span className="h-4 w-4" />
                  )
                }
                className={disabled ? "cursor-not-allowed opacity-50" : ""}
              >
                <div className="min-w-0 flex-1">
                  <div className="truncate text-sm">{workspace.name}</div>
                  <div className="mt-0.5 truncate text-[11px] text-muted-foreground">
                    {workspace.accessMode || "未指定权限模式"}
                  </div>
                </div>
              </DropdownItem>
            );
          })
        )}

        <DropdownDivider />
        <DropdownItem
          onClick={() => void loadWorkspaces()}
          icon={<RefreshCw className="h-4 w-4" />}
        >
          刷新工作空间权限
        </DropdownItem>
      </div>
    </Dropdown>
  );
};
