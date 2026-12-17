import React, { useEffect, useRef, useState } from "react";
import {
  Plus,
  Edit,
  Trash2,
  Search,
  Mail,
  Calendar,
  Link,
  Power,
  Upload,
  Eye,
  RefreshCw,
  CheckCircle2,
  Ban,
} from "lucide-react";
import { Button } from "../ui/button";
import { Input } from "../ui/input";
import { ConfirmModal } from "../ui/modal";
import WorkspaceAccessDrawer from "./WorkspaceAccessDrawer";
import EditUserDrawer from "./EditUserDrawer";
import BatchImportModal from "./BatchImportModal";
import UserDetailDrawer from "./UserDetailDrawer";
import {
  deleteUser,
  getUserDetail,
  isMockMode,
  listUsersPaginated,
  toggleUserStatus,
  UserItem,
} from "../../services/permission";
import {
  getBackgroundTask,
  isTerminalBackgroundTaskStatus,
  listCsvUserImportBackgroundTasks,
  pickLatestNonTerminalCsvImportTask,
  type BackgroundTaskItemResult,
} from "../../services/user";
import { toast } from "sonner";

const PAGE_SIZE = 10;

/** 生成最多 5 个连续页码，带首尾省略 */
function getPageNumbers(
  current: number,
  totalPages: number,
): (number | "ellipsis")[] {
  if (totalPages <= 5) {
    return Array.from({ length: totalPages }, (_, i) => i + 1);
  }
  const out: (number | "ellipsis")[] = [];
  let start = Math.max(1, current - 2);
  let end = Math.min(totalPages, start + 4);
  if (end - start < 4) start = Math.max(1, end - 4);
  if (start > 1) {
    out.push(1);
    if (start > 2) out.push("ellipsis");
  }
  for (let i = start; i <= end; i++) out.push(i);
  if (end < totalPages) {
    if (end < totalPages - 1) out.push("ellipsis");
    out.push(totalPages);
  }
  return out;
}

/** 格式化最后登录时间（ISO 或时间戳转为本地展示） */
function formatLastLogin(value: string | undefined): string {
  if (!value) return "—";
  const d = new Date(value);
  if (Number.isNaN(d.getTime())) return value;
  return d.toLocaleString("zh-CN", { dateStyle: "short", timeStyle: "short" });
}

const UserManagementPanel: React.FC = () => {
  const [searchQuery, setSearchQuery] = useState("");
  const [searchApplied, setSearchApplied] = useState("");
  const [users, setUsers] = useState<UserItem[]>([]);
  const [total, setTotal] = useState(0);
  const [pageNumber, setPageNumber] = useState(1);
  const [isLoading, setIsLoading] = useState(true);
  const [isRefreshing, setIsRefreshing] = useState(false);
  const [loadError, setLoadError] = useState<string | null>(null);
  const skipListEffectRef = useRef(false);
  const [showResourceDrawer, setShowResourceDrawer] = useState(false);
  const [showEditDrawer, setShowEditDrawer] = useState(false);
  const [showCreateDrawer, setShowCreateDrawer] = useState(false);
  const [selectedUser, setSelectedUser] = useState<any>(null);
  const [statusFilter, setStatusFilter] = useState("all");
  const [groupFilter, setGroupFilter] = useState("all");
  const [showConfirmModal, setShowConfirmModal] = useState(false);
  const [confirmAction, setConfirmAction] = useState<{
    type: "toggle" | "delete";
    user: any;
  } | null>(null);
  const [confirmLoading, setConfirmLoading] = useState(false);
  const [confirmError, setConfirmError] = useState<string | null>(null);
  const [showBatchImportModal, setShowBatchImportModal] = useState(false);
  const [showDetailDrawer, setShowDetailDrawer] = useState(false);
  const [resumedImportTask, setResumedImportTask] =
    useState<BackgroundTaskItemResult | null>(null);
  const [showImportProgressModal, setShowImportProgressModal] = useState(false);
  const pageNumberRef = useRef(pageNumber);
  pageNumberRef.current = pageNumber;

  const loadUserList = async (
    page = 1,
    search?: string,
    options?: { fullPageLoading?: boolean },
  ) => {
    const fullPageLoading = options?.fullPageLoading !== false;
    try {
      if (fullPageLoading) {
        setIsLoading(true);
      }
      setLoadError(null);
      const res = await listUsersPaginated({
        pageNumber: page,
        pageSize: PAGE_SIZE,
        search: search?.trim() || undefined,
      });
      setUsers(res.items);
      setTotal(res.total);
      setPageNumber(res.pageNumber);
    } catch (error) {
      const message =
        error instanceof Error ? error.message : "用户列表加载失败，请重试";
      setLoadError(message);
    } finally {
      if (fullPageLoading) {
        setIsLoading(false);
      }
    }
  };

  /** 回到第一页并重新拉取本地用户基本信息，不整页替换为加载中。 */
  const handleRefreshList = async () => {
    setIsRefreshing(true);
    setLoadError(null);
    skipListEffectRef.current = true;
    setPageNumber(1);
    try {
      await loadUserList(1, searchApplied || undefined, {
        fullPageLoading: false,
      });
    } finally {
      skipListEffectRef.current = false;
      setIsRefreshing(false);
    }
  };

  const handleSearch = () => {
    const trimmed = searchQuery.trim();
    setSearchApplied(trimmed);
    setPageNumber(1);
    // 无论当前页码如何，直接触发加载，确保空搜索也等同于刷新
    void loadUserList(1, trimmed || undefined);
  };

  useEffect(() => {
    if (skipListEffectRef.current) {
      skipListEffectRef.current = false;
      return;
    }
    void loadUserList(pageNumber, searchApplied || undefined);
  }, [pageNumber, searchApplied]);

  /** 关闭批量导入弹窗后：发现未终态 CSV 导入任务并仅轮询单条 GET /manage/tasks/{id}（约 5s）；弹窗打开时不与弹窗内轮询并行 */
  useEffect(() => {
    if (isMockMode() || showBatchImportModal) {
      return;
    }
    let cancelled = false;
    let timeoutId: ReturnType<typeof setTimeout> | undefined;

    const clearPollTimer = () => {
      if (timeoutId !== undefined) {
        window.clearTimeout(timeoutId);
        timeoutId = undefined;
      }
    };

    const start = async () => {
      try {
        const list = await listCsvUserImportBackgroundTasks();
        if (cancelled) return;
        const picked = pickLatestNonTerminalCsvImportTask(list);
        if (!picked) {
          setResumedImportTask(null);
          return;
        }

        const pollOnce = async (taskId: string) => {
          if (cancelled) return;
          try {
            const task = await getBackgroundTask(taskId);
            if (cancelled) return;
            setResumedImportTask(task);
            if (isTerminalBackgroundTaskStatus(task.status)) {
              setResumedImportTask(null);
              if (task.status === "SUCCEEDED") {
                toast.success("后台批量导入已完成");
              } else if (task.status === "FAILED") {
                toast.error(task.message || "后台批量导入失败");
              } else if (task.status === "CANCELLED") {
                toast.info("导入任务已取消");
              }
              void loadUserList(
                pageNumberRef.current,
                searchApplied || undefined,
                {
                  fullPageLoading: false,
                },
              );
              return;
            }
            timeoutId = window.setTimeout(() => void pollOnce(taskId), 5_000);
          } catch {
            if (!cancelled) setResumedImportTask(null);
          }
        };

        await pollOnce(picked.taskId);
      } catch {
        if (!cancelled) setResumedImportTask(null);
      }
    };

    void start();

    return () => {
      cancelled = true;
      clearPollTimer();
    };
  }, [showBatchImportModal, searchApplied]);

  const importProgressActive =
    resumedImportTask !== null &&
    !isTerminalBackgroundTaskStatus(resumedImportTask.status);

  const availableGroups = Array.from(
    new Set(users.map((item) => item.group).filter(Boolean)),
  );

  // 不再使用前端过滤，直接使用后端返回的 users
  const displayUsers = users.filter((user) => {
    const matchesStatus =
      statusFilter === "all" || user.status === statusFilter;
    const matchesGroup = groupFilter === "all" || user.group === groupFilter;
    return matchesStatus && matchesGroup;
  });

  const handleViewDetail = (user: any) => {
    setSelectedUser(user);
    setShowDetailDrawer(true);
  };

  const handleEdit = (user: any) => {
    setSelectedUser(user);
    setShowEditDrawer(true);
  };

  const handleManageResources = (user: any) => {
    setSelectedUser(user);
    setShowResourceDrawer(true);
  };

  const handleToggleStatus = (user: any) => {
    setConfirmAction({ type: "toggle", user });
    setShowConfirmModal(true);
  };

  const handleDelete = (user: any) => {
    setConfirmAction({ type: "delete", user });
    setShowConfirmModal(true);
  };

  const handleConfirm = () => {
    if (!confirmAction) return;

    const run = async () => {
      setConfirmLoading(true);
      setConfirmError(null);
      try {
        if (confirmAction.type === "toggle") {
          const userId = confirmAction.user.id;
          await toggleUserStatus(userId, confirmAction.user.status);
          const updated = await getUserDetail(userId);
          setUsers((prev) =>
            prev.map((u) =>
              u.id === userId ? { ...u, status: updated.status } : u,
            ),
          );
          toast.success("用户状态更新成功");
          setShowConfirmModal(false);
          setConfirmAction(null);
        } else if (confirmAction.type === "delete") {
          await deleteUser(confirmAction.user.id);
          toast.success("用户删除成功");
          await loadUserList(pageNumber);
          setShowConfirmModal(false);
          setConfirmAction(null);
        }
      } catch (error) {
        const message =
          error instanceof Error ? error.message : "操作失败，请重试";
        setConfirmError(message);
        toast.error(message);
      } finally {
        setConfirmLoading(false);
      }
    };
    void run();
  };

  const handleCancelConfirm = () => {
    setShowConfirmModal(false);
    setConfirmAction(null);
    setConfirmError(null);
  };

  const getConfirmModalProps = () => {
    if (!confirmAction) return null;

    if (confirmAction.type === "toggle") {
      const isDisabling = confirmAction.user.status === "active";
      return {
        title: isDisabling ? "禁用用户" : "启用用户",
        message: isDisabling
          ? `确定要禁用用户 ${confirmAction.user.name} 吗？\n\n禁用后该用户将无法继续使用系统，所有权限将被暂时撤销。`
          : `确定要启用用户 ${confirmAction.user.name} 吗？`,
        confirmText: isDisabling ? "禁用" : "启用",
        type: isDisabling ? ("warning" as const) : ("info" as const),
      };
    } else {
      return {
        title: "删除用户",
        message: `确定要删除用户 ${confirmAction.user.name} 吗？\n\n此操作不可恢复，用户的所有数据将被永久删除。`,
        confirmText: "删除",
        type: "danger" as const,
      };
    }
  };

  const totalPages = Math.max(1, Math.ceil(total / PAGE_SIZE));
  const pageNumbers = getPageNumbers(pageNumber, totalPages);

  if (isLoading) {
    return (
      <div className="text-sm text-gray-500 py-8 text-center">
        用户列表加载中...
      </div>
    );
  }

  if (loadError) {
    return (
      <div className="py-8 text-center space-y-3">
        <p className="text-sm text-red-600">{loadError}</p>
        <Button variant="outline" onClick={() => void loadUserList(pageNumber)}>
          重试
        </Button>
      </div>
    );
  }

  const opBtnBase =
    "inline-flex h-8 w-8 shrink-0 cursor-pointer items-center justify-center rounded-lg transition-colors focus:outline-none focus-visible:ring-2 disabled:pointer-events-none disabled:opacity-50";
  const opBtnNeutral = `${opBtnBase} bg-transparent text-[#151517] hover:bg-black/[0.04] active:bg-black/[0.06] focus-visible:ring-[#151517]/20`;
  const opBtnBlue = `${opBtnBase} bg-transparent text-[#0033CC] hover:bg-[#0033CC]/[0.08] hover:text-[#002299] active:bg-[#0033CC]/12 focus-visible:ring-[#0033CC]/30`;
  const opBtnRed = `${opBtnBase} bg-transparent text-red-600 hover:bg-red-50 hover:text-red-700 active:bg-red-100/80 focus-visible:ring-red-500/35`;

  return (
    <div className="space-y-4 font-['PingFang_SC',sans-serif]">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div className="flex flex-wrap items-center gap-3 flex-1 min-w-0">
          <div className="relative flex-1 max-w-md min-w-[200px] flex items-center gap-2">
            <Search className="w-4 h-4 absolute left-3 top-1/2 transform -translate-y-1/2 text-[#BFBFBF]" />
            <Input
              placeholder="搜索"
              value={searchQuery}
              onChange={(e) => setSearchQuery(e.target.value)}
              onKeyDown={(e) => e.key === "Enter" && handleSearch()}
              className="pl-10 flex-1 min-w-0 rounded-lg border-[#E8E8E8] bg-white text-[#151517] placeholder:text-[#BFBFBF]"
            />
            <Button
              variant="outline"
              className="shrink-0 whitespace-nowrap rounded-lg border-[#E8E8E8] text-[#333333] hover:bg-[#FAFAFA]"
              onClick={handleSearch}
            >
              搜索
            </Button>
          </div>
          <select
            value={groupFilter}
            onChange={(e) => setGroupFilter(e.target.value)}
            aria-label="按用户组筛选"
            className="px-3 py-2 border border-[#E8E8E8] rounded-lg text-sm text-[#333333] bg-white focus:outline-none focus:ring-2 focus:ring-[#0033CC]/25"
          >
            <option value="all">全部用户组</option>
            {availableGroups.map((group) => (
              <option key={group} value={group}>
                {group}
              </option>
            ))}
          </select>
          <select
            value={statusFilter}
            onChange={(e) => setStatusFilter(e.target.value)}
            aria-label="按状态筛选"
            className="px-3 py-2 border border-[#E8E8E8] rounded-lg text-sm text-[#333333] bg-white focus:outline-none focus:ring-2 focus:ring-[#0033CC]/25"
          >
            <option value="all">全部状态</option>
            <option value="active">已启用</option>
            <option value="disabled">已禁用</option>
          </select>
        </div>
        <div className="flex flex-wrap items-center gap-2 shrink-0">
          <Button
            type="button"
            variant="outline"
            className={`rounded-lg border-[#E8E8E8] text-[#333333] hover:bg-[#FAFAFA] ${
              importProgressActive
                ? "ring-2 ring-red-600 ring-offset-2 border-red-300"
                : ""
            }`}
            onClick={() => {
              if (!resumedImportTask) {
                toast.info("当前没有进行中的批量导入");
                return;
              }
              setShowImportProgressModal(true);
            }}
          >
            导入进度
          </Button>
          <Button
            variant="outline"
            className="rounded-lg border-[#151517] bg-white text-[#151517] hover:bg-[#FAFAFA]"
            onClick={() => setShowBatchImportModal(true)}
          >
            <Upload className="w-4 h-4 mr-2" />
            批量导入
          </Button>
          <Button
            className="rounded-lg bg-[#151517] text-white hover:bg-[#333333]"
            onClick={() => setShowCreateDrawer(true)}
          >
            <Plus className="w-4 h-4 mr-2" />
            新建用户
          </Button>
          <Button
            type="button"
            variant="outline"
            className="rounded-lg border-[#E8E8E8] p-2 text-[#333333] hover:bg-[#FAFAFA]"
            disabled={isRefreshing}
            onClick={() => void handleRefreshList()}
            title="刷新列表（第一页）"
            aria-label="刷新用户列表"
          >
            <RefreshCw
              className={`h-4 w-4 ${isRefreshing ? "animate-spin" : ""}`}
            />
          </Button>
        </div>
      </div>

      <div className="border border-[#F0F0F0] rounded-lg overflow-x-auto bg-white shadow-sm">
        <table className="w-full min-w-[880px] table-fixed">
          <colgroup>
            <col className="w-[260px]" />
            <col className="w-[160px]" />
            <col className="w-[220px]" />
            <col className="w-[100px]" />
            <col className="w-[224px]" />
          </colgroup>
          <thead className="bg-[#FAFAFA] border-b border-[#F0F0F0]">
            <tr>
              <th className="px-3 py-3 text-left text-xs font-medium text-[#8C8C8C] whitespace-nowrap">
                用户信息
              </th>
              <th className="px-3 py-3 text-left text-xs font-medium text-[#8C8C8C] whitespace-nowrap">
                用户组
              </th>
              <th className="px-3 py-3 text-left text-sm font-semibold text-[#0A0A0B] whitespace-nowrap">
                权限与配额
              </th>
              <th className="px-3 py-3 text-left text-xs font-medium text-[#8C8C8C] whitespace-nowrap">
                状态
              </th>
              <th className="px-3 py-3 text-left text-xs font-medium text-[#8C8C8C] whitespace-nowrap">
                操作
              </th>
            </tr>
          </thead>
          <tbody className="divide-y divide-[#F0F0F0]">
            {displayUsers.map((user) => (
              <tr
                key={user.id}
                className="hover:bg-[#FAFAFA]/90 transition-colors"
              >
                <td className="min-w-0 max-w-0 px-3 py-2 align-top">
                  <div className="min-w-0">
                    <p
                      className="line-clamp-2 w-full min-w-0 break-all text-sm font-semibold leading-snug text-[#151517]"
                      title={user.name}
                    >
                      {user.name}
                    </p>
                    <div className="mt-1 flex min-w-0 items-start gap-1.5 text-xs leading-normal text-gray-500">
                      <span
                        className="mt-0.5 inline-flex shrink-0 text-sm leading-none text-gray-500"
                        aria-hidden
                      >
                        <Mail className="size-[1em]" strokeWidth={2} />
                      </span>
                      <span
                        className="min-w-0 flex-1 break-all leading-snug line-clamp-2"
                        title={user.email}
                      >
                        {user.email}
                      </span>
                    </div>
                    <div className="mt-1 flex min-w-0 items-start gap-1.5 text-xs leading-normal text-gray-500">
                      <span
                        className="mt-0.5 inline-flex shrink-0 text-sm leading-none text-gray-500"
                        aria-hidden
                      >
                        <Calendar className="size-[1em]" strokeWidth={2} />
                      </span>
                      <span className="min-w-0 flex-1 break-all leading-snug line-clamp-2">
                        最后登录: {formatLastLogin(user.lastLogin)}
                      </span>
                    </div>
                  </div>
                </td>
                <td className="min-w-0 max-w-0 px-3 py-2 text-left align-middle">
                  <span
                    className="inline-flex w-full min-w-0 max-w-full items-center break-all line-clamp-2"
                    style={{
                      fontFamily: "PingFang SC",
                      fontSize: "14px",
                      fontWeight: 500,
                      lineHeight: "22px",
                      letterSpacing: "normal",
                      color: "#0A0A0B",
                    }}
                    title={user.group}
                  >
                    {user.group}
                  </span>
                </td>
                <td className="min-w-0 max-w-0 px-3 py-2 text-left align-middle">
                  <button
                    type="button"
                    onClick={() => handleManageResources(user)}
                    className="inline-flex items-center gap-2 rounded-lg border border-blue-100 bg-blue-50 px-3 py-2 text-sm font-medium text-[#3265FF] hover:bg-blue-100"
                  >
                    <Link className="h-4 w-4" />
                    工作空间、资源与配额
                  </button>
                </td>
                <td className="min-w-0 max-w-0 px-3 py-2 text-left align-middle">
                  {user.status === "active" ? (
                    <span className="inline-flex items-center gap-1 rounded-full border border-green-200 bg-green-50 px-2 py-0.5 text-xs font-medium text-green-700">
                      <CheckCircle2 className="h-3 w-3 shrink-0" aria-hidden />
                      已启用
                    </span>
                  ) : (
                    <span className="inline-flex items-center gap-1 rounded-full border border-amber-200 bg-amber-50 px-2 py-0.5 text-xs font-medium text-amber-800">
                      <Ban className="h-3 w-3 shrink-0" aria-hidden />
                      已禁用
                    </span>
                  )}
                </td>
                <td className="min-w-0 max-w-0 px-1.5 py-2 align-middle">
                  <div className="flex flex-wrap items-center justify-start gap-0.5">
                    <button
                      type="button"
                      className={opBtnNeutral}
                      onClick={() => handleViewDetail(user)}
                      title="查看详情"
                    >
                      <Eye className="h-4 w-4" strokeWidth={2} aria-hidden />
                    </button>
                    <button
                      type="button"
                      className={opBtnBlue}
                      onClick={() => handleManageResources(user)}
                      title="工作空间、资源与配额"
                    >
                      <Link className="h-4 w-4" strokeWidth={2} aria-hidden />
                    </button>
                    <button
                      type="button"
                      className={opBtnBlue}
                      onClick={() => handleEdit(user)}
                      title="编辑"
                    >
                      <Edit className="h-4 w-4" strokeWidth={2} aria-hidden />
                    </button>
                    <button
                      type="button"
                      className={opBtnNeutral}
                      onClick={() => handleToggleStatus(user)}
                      title={user.status === "active" ? "禁用用户" : "启用用户"}
                    >
                      <Power className="h-4 w-4" strokeWidth={2} aria-hidden />
                    </button>
                    <button
                      type="button"
                      className={opBtnRed}
                      onClick={() => handleDelete(user)}
                      title="删除"
                    >
                      <Trash2 className="h-4 w-4" strokeWidth={2} aria-hidden />
                    </button>
                  </div>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      {displayUsers.length === 0 && (
        <div className="text-center py-12">
          <Search className="w-12 h-12 text-gray-400 mx-auto mb-4" />
          <p className="text-gray-500">没有找到匹配的用户</p>
        </div>
      )}

      {total > 0 && (
        <div className="flex items-center justify-between px-4 py-3 border-t border-[#F0F0F0] bg-white text-sm text-[#8C8C8C] flex-wrap gap-2">
          <span>
            共 {totalPages} 页，共 {total} 条，每页 {PAGE_SIZE} 条
          </span>
          <div className="flex items-center gap-1">
            {pageNumbers.map((p, i) =>
              p === "ellipsis" ? (
                <span key={`e-${i}`} className="px-1">
                  …
                </span>
              ) : (
                <Button
                  key={p}
                  size="sm"
                  variant={pageNumber === p ? "default" : "outline"}
                  className="min-w-8 h-8 p-0"
                  disabled={isLoading}
                  onClick={() => setPageNumber(p)}
                >
                  {p}
                </Button>
              ),
            )}
          </div>
        </div>
      )}

      {showResourceDrawer && selectedUser && (
        <WorkspaceAccessDrawer
          isOpen={showResourceDrawer}
          subjectType="user"
          subjectId={selectedUser.id}
          subjectName={selectedUser.name}
          onClose={() => {
            setShowResourceDrawer(false);
            setSelectedUser(null);
          }}
          onSuccess={() => {
            void loadUserList(pageNumber);
          }}
        />
      )}

      {showEditDrawer && selectedUser && (
        <EditUserDrawer
          isOpen={showEditDrawer}
          user={selectedUser}
          onClose={() => {
            setShowEditDrawer(false);
            setSelectedUser(null);
          }}
          onSuccess={() => {
            toast.success("用户更新成功");
          }}
        />
      )}

      {showCreateDrawer && (
        <EditUserDrawer
          isOpen={showCreateDrawer}
          onClose={() => setShowCreateDrawer(false)}
          onSuccess={() => {
            setShowCreateDrawer(false);
            toast.success("用户创建成功");
            void loadUserList(pageNumber);
          }}
        />
      )}

      {showConfirmModal && confirmAction && (
        <ConfirmModal
          isOpen={showConfirmModal}
          {...getConfirmModalProps()!}
          onConfirm={handleConfirm}
          onCancel={handleCancelConfirm}
          confirmLoading={confirmLoading}
          confirmError={confirmError}
        />
      )}

      {showImportProgressModal && resumedImportTask && (
        <div className="fixed inset-0 z-50 overflow-hidden">
          <div
            className="absolute inset-0 bg-black bg-opacity-50"
            onClick={() => setShowImportProgressModal(false)}
            aria-hidden
          />
          <div className="absolute left-1/2 top-1/2 w-[min(100%,420px)] -translate-x-1/2 -translate-y-1/2 rounded-lg border border-gray-200 bg-white p-6 shadow-xl">
            <div className="flex items-start justify-between gap-3">
              <h3 className="text-lg font-semibold text-gray-900">导入进度</h3>
              <Button
                type="button"
                variant="ghost"
                size="sm"
                className="shrink-0"
                onClick={() => setShowImportProgressModal(false)}
              >
                关闭
              </Button>
            </div>
            <p className="mt-3 text-sm text-gray-600 break-all">
              任务 ID：{resumedImportTask.taskId}
            </p>
            <dl className="mt-4 space-y-2 text-sm">
              <div className="flex justify-between gap-4">
                <dt className="text-gray-500">状态</dt>
                <dd className="font-medium text-gray-900">
                  {resumedImportTask.status}
                </dd>
              </div>
              <div className="flex justify-between gap-4">
                <dt className="text-gray-500">阶段</dt>
                <dd className="font-medium text-gray-900">
                  {resumedImportTask.phase ?? "—"}
                </dd>
              </div>
              <div className="flex justify-between gap-4">
                <dt className="text-gray-500">进度</dt>
                <dd className="font-medium text-gray-900">
                  {resumedImportTask.progress ?? 0}%
                </dd>
              </div>
              {resumedImportTask.message ? (
                <div className="pt-1">
                  <dt className="text-gray-500">消息</dt>
                  <dd className="mt-1 text-gray-800 break-words">
                    {resumedImportTask.message}
                  </dd>
                </div>
              ) : null}
            </dl>
            {importProgressActive ? (
              <p className="mt-4 text-xs text-gray-500">
                约每 5 秒自动刷新，完成后将提示并更新列表。
              </p>
            ) : null}
          </div>
        </div>
      )}

      {showBatchImportModal && (
        <BatchImportModal
          isOpen={showBatchImportModal}
          onClose={() => setShowBatchImportModal(false)}
          onSuccess={() => {
            setShowBatchImportModal(false);
            toast.success("批量导入成功");
            void loadUserList(pageNumber);
          }}
        />
      )}

      {showDetailDrawer && selectedUser && (
        <UserDetailDrawer
          isOpen={showDetailDrawer}
          user={selectedUser}
          onClose={() => {
            setShowDetailDrawer(false);
            setSelectedUser(null);
          }}
        />
      )}
    </div>
  );
};

export default UserManagementPanel;
