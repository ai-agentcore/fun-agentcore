import React, { useEffect, useMemo, useState } from "react";
import {
  CheckCircle2,
  Globe2,
  Layers,
  RefreshCw,
  Search,
  ShieldCheck,
} from "lucide-react";
import { toast } from "sonner";
import { Button } from "../ui/button";
import {
  listResourceWorkspaces,
  type ResourceWorkspaceItem,
} from "../../services/resource";

const PAGE_SIZE = 10;

function formatTime(value?: string): string {
  if (!value) return "—";
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) return value;
  return date.toLocaleString("zh-CN", {
    dateStyle: "medium",
    timeStyle: "short",
  });
}

function statusLabel(status?: string): string {
  if (!status) return "未知";
  if (status.toLowerCase() === "initialized") return "可用";
  return status;
}

function isReady(status?: string): boolean {
  return status?.toLowerCase() === "initialized";
}

function getPageNumbers(
  current: number,
  totalPages: number,
): (number | "ellipsis")[] {
  if (totalPages <= 5) {
    return Array.from({ length: totalPages }, (_, index) => index + 1);
  }
  const result: (number | "ellipsis")[] = [];
  let start = Math.max(1, current - 2);
  let end = Math.min(totalPages, start + 4);
  if (end - start < 4) start = Math.max(1, end - 4);
  if (start > 1) {
    result.push(1);
    if (start > 2) result.push("ellipsis");
  }
  for (let page = start; page <= end; page += 1) result.push(page);
  if (end < totalPages) {
    if (end < totalPages - 1) result.push("ellipsis");
    result.push(totalPages);
  }
  return result;
}

const WorkspacePanel: React.FC = () => {
  const [workspaces, setWorkspaces] = useState<ResourceWorkspaceItem[]>([]);
  const [searchQuery, setSearchQuery] = useState("");
  const [pageNumber, setPageNumber] = useState(1);
  const [isLoading, setIsLoading] = useState(true);
  const [isRefreshing, setIsRefreshing] = useState(false);
  const [loadError, setLoadError] = useState<string | null>(null);

  const loadWorkspaces = async (force = false) => {
    try {
      if (force) setIsRefreshing(true);
      else setIsLoading(true);
      setLoadError(null);
      const items = await listResourceWorkspaces({ force });
      setWorkspaces(items);
      if (force) toast.success("工作空间列表已刷新");
    } catch (error) {
      setLoadError(
        error instanceof Error ? error.message : "工作空间加载失败，请重试",
      );
    } finally {
      setIsLoading(false);
      setIsRefreshing(false);
    }
  };

  useEffect(() => {
    void loadWorkspaces();
  }, []);

  useEffect(() => {
    setPageNumber(1);
  }, [searchQuery]);

  const filteredWorkspaces = useMemo(() => {
    const keyword = searchQuery.trim().toLowerCase();
    if (!keyword) return workspaces;
    return workspaces.filter((workspace) =>
      [workspace.name, workspace.status].some((value) =>
        value?.toLowerCase().includes(keyword),
      ),
    );
  }, [searchQuery, workspaces]);

  const totalPages = Math.max(
    1,
    Math.ceil(filteredWorkspaces.length / PAGE_SIZE),
  );
  const safePageNumber = Math.min(pageNumber, totalPages);
  const pageItems = filteredWorkspaces.slice(
    (safePageNumber - 1) * PAGE_SIZE,
    safePageNumber * PAGE_SIZE,
  );
  const pageNumbers = getPageNumbers(safePageNumber, totalPages);

  if (isLoading) {
    return (
      <div className="py-12 text-center text-sm text-[#A3A3A5]">
        工作空间加载中...
      </div>
    );
  }

  if (loadError) {
    return (
      <div className="space-y-3 py-8 text-center">
        <p className="text-sm text-red-600">{loadError}</p>
        <Button variant="outline" onClick={() => void loadWorkspaces(true)}>
          重试
        </Button>
      </div>
    );
  }

  return (
    <div className="space-y-4 font-['PingFang_SC',sans-serif]">
      <div className="flex items-start gap-3 rounded-lg border border-[#D9E5FF] bg-[#F4F7FF] px-4 py-3">
        <ShieldCheck className="mt-0.5 h-5 w-5 shrink-0 text-[#3265FF]" />
        <div>
          <p className="text-sm font-medium text-[#1A3F9E]">
            工作空间之间相互隔离
          </p>
          <p className="mt-1 text-xs leading-5 text-[#5670A8]">
            FunAgent
            只读取工作空间目录并管理用户、用户组授权，不创建、编辑或删除工作空间。资源授权请在用户或用户组管理中配置。
          </p>
        </div>
      </div>

      <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
        <div className="relative w-full max-w-[420px]">
          <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-[#A3A3A5]" />
          <input
            type="search"
            placeholder="按名称或状态搜索"
            value={searchQuery}
            onChange={(event) => setSearchQuery(event.target.value)}
            className="h-9 w-full rounded-lg border border-[#E3E4E6] bg-white py-1 pl-10 pr-3 text-sm text-[#0A0A0B] shadow-[0_1px_2px_rgba(0,0,0,0.05)] placeholder:text-[#A3A3A5] focus:outline-none focus:ring-2 focus:ring-[#0A0A0B]/15"
          />
        </div>
        <button
          type="button"
          disabled={isRefreshing}
          title="刷新工作空间"
          aria-label="刷新工作空间列表"
          onClick={() => void loadWorkspaces(true)}
          className="inline-flex h-9 items-center justify-center gap-2 rounded-lg border border-[#E3E4E6] bg-white px-3 text-sm text-[#151517] shadow-[0_1px_2px_rgba(0,0,0,0.05)] transition hover:bg-[#FAFAFA] disabled:pointer-events-none disabled:opacity-50"
        >
          <RefreshCw
            className={`h-4 w-4 ${isRefreshing ? "animate-spin" : ""}`}
          />
          刷新
        </button>
      </div>

      <div className="overflow-x-auto">
        <table className="w-full min-w-[560px] table-fixed border-collapse text-left">
          <colgroup>
            <col className="w-[46%]" />
            <col className="w-[22%]" />
            <col className="w-[32%]" />
          </colgroup>
          <thead>
            <tr>
              {["工作空间名称", "状态", "创建时间"].map((title) => (
                <th
                  key={title}
                  className="h-10 border-b border-[#E3E4E6] bg-[#FAFAFA] px-3 text-sm font-medium text-[#151517]"
                >
                  {title}
                </th>
              ))}
            </tr>
          </thead>
          <tbody>
            {pageItems.map((workspace) => (
              <tr key={workspace.id}>
                <td className="border-b border-[#E3E4E6] px-3 py-4 align-middle">
                  <div className="flex items-center gap-2">
                    <Globe2 className="h-4 w-4 shrink-0 text-[#3265FF]" />
                    <span className="break-all text-sm font-medium text-[#0A0A0B]">
                      {workspace.name || "—"}
                    </span>
                  </div>
                </td>
                <td className="border-b border-[#E3E4E6] px-3 py-4">
                  <span
                    className={
                      isReady(workspace.status)
                        ? "inline-flex items-center gap-1.5 rounded-lg bg-[#EAFAEC] px-2 py-[3px] text-[11px] font-medium text-[#038E4A]"
                        : "inline-flex items-center rounded-lg bg-[#F3F3F5] px-2 py-[3px] text-[11px] font-medium text-[#747476]"
                    }
                  >
                    {isReady(workspace.status) && (
                      <CheckCircle2 className="h-3 w-3" />
                    )}
                    {statusLabel(workspace.status)}
                  </span>
                </td>
                <td className="border-b border-[#E3E4E6] px-3 py-4 text-sm text-[#747476]">
                  {formatTime(workspace.createTime)}
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      {pageItems.length === 0 && (
        <div className="py-12 text-center">
          <Layers className="mx-auto mb-4 h-12 w-12 text-[#A3A3A5]" />
          <p className="text-sm text-[#A3A3A5]">没有找到匹配的工作空间</p>
        </div>
      )}

      {filteredWorkspaces.length > 0 && (
        <div className="flex flex-wrap items-center justify-between gap-2 border-t border-[#E3E4E6] px-1 py-3 text-sm text-[#747476]">
          <span>
            共 {filteredWorkspaces.length} 个工作空间，第 {safePageNumber}/
            {totalPages} 页
          </span>
          <div className="flex items-center gap-1">
            {pageNumbers.map((page, index) =>
              page === "ellipsis" ? (
                <span key={`ellipsis-${index}`} className="px-1">
                  …
                </span>
              ) : (
                <Button
                  key={page}
                  size="sm"
                  variant={safePageNumber === page ? "default" : "outline"}
                  className="h-8 min-w-8 p-0"
                  onClick={() => setPageNumber(page)}
                >
                  {page}
                </Button>
              ),
            )}
          </div>
        </div>
      )}
    </div>
  );
};

export default WorkspacePanel;
