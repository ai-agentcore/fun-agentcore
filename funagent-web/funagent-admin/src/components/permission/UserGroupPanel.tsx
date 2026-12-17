import React, { useEffect, useState } from "react";
import {
  Plus,
  Edit,
  Trash2,
  Users,
  Search,
  UserPlus,
  Link,
  Loader2,
  RefreshCw,
} from "lucide-react";
import { Button } from "../ui/button";
import { Input } from "../ui/input";
import { ConfirmModal } from "../ui/modal";
import WorkspaceAccessDrawer from "./WorkspaceAccessDrawer";
import EditUserGroupDrawer from "./EditUserGroupDrawer";
import CreateUserGroupModal from "./CreateUserGroupModal";
import {
  deleteUserGroup,
  listUserGroupsPaginated,
  setUserGroupAsDefault,
  type UserGroupItem,
} from "../../services/permission";
import {
  useErrorModal,
  errorToModalOptions,
} from "../../contexts/ErrorModalContext";
import { toast } from "sonner";
import { formatUserGroupCreatedAtDisplay } from "../../utils/formatUserGroupCreatedAt";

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

const UserGroupPanel: React.FC = () => {
  const { showError } = useErrorModal();
  const [searchQuery, setSearchQuery] = useState("");
  const [searchApplied, setSearchApplied] = useState("");
  const [userGroups, setUserGroups] = useState<UserGroupItem[]>([]);
  const [total, setTotal] = useState(0);
  const [pageNumber, setPageNumber] = useState(1);
  const [isLoading, setIsLoading] = useState(true);
  const [loadError, setLoadError] = useState<string | null>(null);
  const [showResourceDrawer, setShowResourceDrawer] = useState(false);
  const [showEditDrawer, setShowEditDrawer] = useState(false);
  const [showCreateDrawer, setShowCreateDrawer] = useState(false);
  const [deleteConfirmGroupId, setDeleteConfirmGroupId] = useState<
    string | null
  >(null);
  const [selectedGroup, setSelectedGroup] = useState<any>(null);
  const [isActionLoading, setIsActionLoading] = useState(false);
  const [isRefreshing, setIsRefreshing] = useState(false);

  const loadGroups = async (
    page = 1,
    name?: string,
    options?: { fullPageLoading?: boolean },
  ) => {
    const fullPageLoading = options?.fullPageLoading !== false;
    try {
      if (fullPageLoading) {
        setIsLoading(true);
      }
      setLoadError(null);
      const res = await listUserGroupsPaginated({
        pageNumber: page,
        pageSize: PAGE_SIZE,
        name: name?.trim() || undefined,
      });
      setUserGroups(res.items);
      setTotal(res.total);
      setPageNumber(res.pageNumber);
    } catch (error) {
      const message =
        error instanceof Error ? error.message : "用户组加载失败，请重试";
      setLoadError(message);
      showError({ ...errorToModalOptions(error), title: "用户组加载失败" });
    } finally {
      if (fullPageLoading) {
        setIsLoading(false);
      }
    }
  };

  const handleSearch = () => {
    const trimmed = searchQuery.trim();
    setSearchApplied(trimmed);
    setPageNumber(1);
    // 无论当前页码如何，直接触发加载，确保空搜索也等同于刷新
    void loadGroups(1, trimmed || undefined);
  };

  const handleRefreshList = async () => {
    setIsRefreshing(true);
    try {
      await loadGroups(pageNumber, searchApplied || undefined);
    } catch (_e) {
      // loadGroups already handles error
    } finally {
      setIsRefreshing(false);
    }
  };

  useEffect(() => {
    void loadGroups(pageNumber, searchApplied || undefined);
  }, [pageNumber, searchApplied]);

  const totalPages = Math.max(1, Math.ceil(total / PAGE_SIZE));
  const pageNumbers = getPageNumbers(pageNumber, totalPages);

  const handleEdit = (group: any) => {
    setSelectedGroup(group);
    setShowEditDrawer(true);
  };

  const handleManageResources = (group: any) => {
    setSelectedGroup(group);
    setShowResourceDrawer(true);
  };

  const handleDeleteClick = (groupId: string) => {
    setDeleteConfirmGroupId(groupId);
  };

  const handleDeleteConfirm = async () => {
    const groupId = deleteConfirmGroupId;
    if (!groupId) return;
    setDeleteConfirmGroupId(null);
    try {
      setIsActionLoading(true);
      await deleteUserGroup(groupId);
      await loadGroups(pageNumber, searchApplied || undefined);
      toast.success("用户组删除成功");
    } catch (error) {
      const message =
        error instanceof Error ? error.message : "删除失败，请重试";
      toast.error(message);
      showError({ ...errorToModalOptions(error), title: "删除用户组失败" });
    } finally {
      setIsActionLoading(false);
    }
  };

  const handleSetDefaultGroup = async (groupId: string) => {
    const target = userGroups.find((g) => g.id === groupId);
    if (target?.isDefault) return;
    try {
      setIsActionLoading(true);
      await setUserGroupAsDefault(groupId);
      await loadGroups(pageNumber, searchApplied || undefined, {
        fullPageLoading: false,
      });
      toast.success("已设为默认用户组");
    } catch (error) {
      const message =
        error instanceof Error ? error.message : "设置失败，请重试";
      toast.error(message);
      showError({ ...errorToModalOptions(error), title: "设置默认用户组失败" });
    } finally {
      setIsActionLoading(false);
    }
  };

  const reloadGroupsWithOverlay = async () => {
    try {
      setIsActionLoading(true);
      await loadGroups(pageNumber, searchApplied || undefined);
    } finally {
      setIsActionLoading(false);
    }
  };

  const isAnyActionLoading = isActionLoading;

  if (isLoading) {
    return (
      <div className="text-sm text-gray-500 py-8 text-center">
        用户组加载中...
      </div>
    );
  }

  if (loadError) {
    return (
      <div className="py-8 text-center space-y-3">
        <p className="text-sm text-red-600">{loadError}</p>
        <Button
          variant="outline"
          onClick={() =>
            void loadGroups(pageNumber, searchApplied || undefined)
          }
        >
          重试
        </Button>
      </div>
    );
  }

  return (
    <div className="relative">
      <ConfirmModal
        isOpen={!!deleteConfirmGroupId}
        title="删除用户组"
        message="确定要删除此用户组吗？"
        confirmText="删除"
        cancelText="取消"
        type="danger"
        onConfirm={() => void handleDeleteConfirm()}
        onCancel={() => setDeleteConfirmGroupId(null)}
      />
      {isAnyActionLoading && (
        <div
          className="fixed inset-0 z-[100] flex items-center justify-center bg-black/40 backdrop-blur-sm"
          aria-busy="true"
          aria-label="操作中"
        >
          <div className="flex flex-col items-center gap-4 rounded-xl bg-white px-8 py-6 shadow-xl">
            <Loader2
              className="h-10 w-10 animate-spin text-gray-600"
              strokeWidth={2}
            />
            <span className="text-sm font-medium text-gray-700">
              正在保存更改，请稍候...
            </span>
          </div>
        </div>
      )}

      <div className="flex flex-col gap-4 border-b border-[#F0F0F0] px-6 py-5 sm:flex-row sm:items-center sm:justify-between">
        <div className="relative min-w-0 flex-1 sm:max-w-xl">
          <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-[#BFBFBF]" />
          <Input
            placeholder="搜索"
            value={searchQuery}
            onChange={(e) => setSearchQuery(e.target.value)}
            onKeyDown={(e) => e.key === "Enter" && handleSearch()}
            className="min-w-0 flex-1 rounded-lg border-[#D9D9D9] bg-white pl-10 placeholder:text-[#BFBFBF]"
          />
        </div>
        <div className="flex shrink-0 flex-wrap items-center justify-end gap-2">
          <Button
            type="button"
            className="rounded-lg bg-black text-white hover:bg-gray-900"
            onClick={() => setShowCreateDrawer(true)}
          >
            <Plus className="mr-2 h-4 w-4" />
            创建用户组
          </Button>
          <Button
            variant="outline"
            className="rounded-lg border-[#D9D9D9]"
            onClick={() => void handleRefreshList()}
            disabled={isRefreshing}
            title="刷新列表"
          >
            {isRefreshing ? (
              <Loader2 className="mr-2 h-4 w-4 animate-spin" />
            ) : (
              <RefreshCw className="mr-2 h-4 w-4" />
            )}
            刷新
          </Button>
        </div>
      </div>

      <div className="overflow-x-auto">
        <table className="w-full min-w-[820px] border-collapse text-left">
          <thead>
            <tr className="border-b border-[#E3E4E6] bg-[#FAFAFA]">
              <th className="h-10 min-w-[216px] whitespace-nowrap py-0 pl-6 pr-4 text-left align-middle text-sm font-medium leading-[22px] text-[#151517] font-['PingFang_SC',sans-serif]">
                用户组名称 / 描述
              </th>
              <th className="h-10 whitespace-nowrap px-4 py-0 text-center align-middle text-sm font-medium leading-[22px] text-[#151517] font-['PingFang_SC',sans-serif]">
                用户数
              </th>
              <th className="h-10 min-w-[245px] whitespace-nowrap px-4 py-0 text-left align-middle text-sm font-medium leading-[22px] text-[#151517] font-['PingFang_SC',sans-serif]">
                权限与配额
              </th>
              <th className="h-10 min-w-[85px] whitespace-nowrap px-4 py-0 text-left align-middle text-sm font-medium leading-[22px] text-[#151517] font-['PingFang_SC',sans-serif]">
                创建时间
              </th>
              <th className="h-10 min-w-[85px] whitespace-nowrap py-0 pl-4 pr-6 text-left align-middle text-sm font-medium leading-[22px] text-[#151517] font-['PingFang_SC',sans-serif]">
                操作
              </th>
            </tr>
          </thead>
          <tbody>
            {userGroups.length === 0 ? (
              <tr>
                <td colSpan={5} className="px-6 py-16 text-center">
                  <Users className="mx-auto mb-3 h-12 w-12 text-[#D9D9D9]" />
                  <p className="text-sm text-[#8C8C8C]">没有找到匹配的用户组</p>
                </td>
              </tr>
            ) : (
              userGroups.map((group) => (
                <tr
                  key={group.id}
                  className="border-b border-[#F0F0F0] bg-white transition-colors hover:bg-[#FAFAFA]"
                >
                  <td className="min-w-[216px] max-w-[336px] px-6 py-4 align-middle">
                    <div className="flex min-w-0 flex-nowrap items-center gap-2">
                      <span
                        className="min-w-0 truncate text-sm font-medium leading-[22px] text-[#0A0A0B] font-['PingFang_SC',sans-serif]"
                        title={group.name}
                      >
                        {group.name}
                      </span>
                      {group.isDefault ? (
                        <span className="shrink-0 rounded-md bg-[#F0F0F0] px-2 py-0.5 text-xs text-[#8C8C8C]">
                          默认
                        </span>
                      ) : (
                        <button
                          type="button"
                          disabled={isAnyActionLoading}
                          onClick={() => void handleSetDefaultGroup(group.id)}
                          className="inline-flex shrink-0 items-center gap-1 rounded-lg bg-transparent text-xs leading-[22px] text-[#0033CC] hover:underline disabled:opacity-50 font-['PingFang_SC',sans-serif]"
                          title="设为默认用户组"
                        >
                          <UserPlus
                            className="h-3 w-3 shrink-0"
                            strokeWidth={2}
                          />
                          设为默认
                        </button>
                      )}
                    </div>
                    <p
                      className="mt-1 max-w-full overflow-hidden text-ellipsis whitespace-nowrap text-sm leading-[22px] text-[#A3A3A5] font-['PingFang_SC',sans-serif]"
                      title={group.description || undefined}
                    >
                      {group.description}
                    </p>
                  </td>
                  <td className="whitespace-nowrap px-4 py-4 text-center align-middle text-sm text-[#333333]">
                    {group.userCount}
                  </td>
                  <td className="min-w-[245px] px-4 py-4 align-middle">
                    <button
                      type="button"
                      onClick={() => handleManageResources(group)}
                      className="inline-flex items-center gap-2 rounded-lg border border-blue-100 bg-blue-50 px-3 py-2 text-sm font-medium text-[#3265FF] hover:bg-blue-100"
                    >
                      <Link className="h-4 w-4" />
                      工作空间、资源与配额
                    </button>
                  </td>
                  <td className="box-border min-h-[60px] min-w-[85px] whitespace-nowrap px-4 py-2 align-middle text-sm leading-[22px] text-[#747476] tabular-nums font-['PingFang_SC',sans-serif]">
                    {formatUserGroupCreatedAtDisplay(group.createdAt)}
                  </td>
                  <td className="whitespace-nowrap py-4 pl-4 pr-6 text-left align-middle">
                    <div className="inline-flex min-w-[85px] items-center justify-start gap-1">
                      <button
                        type="button"
                        disabled={isAnyActionLoading}
                        title="工作空间、资源与配额"
                        onClick={() => handleManageResources(group)}
                        className="flex h-9 w-8 shrink-0 cursor-pointer items-center justify-center rounded-lg bg-transparent text-[#151517] transition-colors hover:bg-black/[0.04] active:bg-black/[0.06] disabled:pointer-events-none disabled:opacity-50 focus:outline-none focus-visible:ring-2 focus-visible:ring-[#151517]/20"
                      >
                        <Link
                          className="h-4 w-4"
                          strokeWidth={1.75}
                          aria-hidden
                        />
                      </button>
                      <button
                        type="button"
                        disabled={isAnyActionLoading}
                        title="编辑"
                        onClick={() => handleEdit(group)}
                        className="flex h-9 w-8 shrink-0 cursor-pointer items-center justify-center rounded-lg bg-transparent text-[#151517] transition-colors hover:bg-black/[0.04] active:bg-black/[0.06] disabled:pointer-events-none disabled:opacity-50 focus:outline-none focus-visible:ring-2 focus-visible:ring-[#151517]/20"
                      >
                        <Edit
                          className="h-4 w-4"
                          strokeWidth={1.75}
                          aria-hidden
                        />
                      </button>
                      <button
                        type="button"
                        disabled={isAnyActionLoading}
                        title="删除"
                        onClick={() => handleDeleteClick(group.id)}
                        className="flex h-9 w-8 shrink-0 cursor-pointer items-center justify-center rounded-lg bg-transparent text-[#151517] transition-colors hover:bg-black/[0.04] active:bg-black/[0.06] disabled:pointer-events-none disabled:opacity-50 focus:outline-none focus-visible:ring-2 focus-visible:ring-[#151517]/20"
                      >
                        <Trash2
                          className="h-4 w-4"
                          strokeWidth={1.75}
                          aria-hidden
                        />
                      </button>
                    </div>
                  </td>
                </tr>
              ))
            )}
          </tbody>
        </table>
      </div>

      {total > 0 && (
        <div className="flex flex-wrap items-center justify-between gap-2 border-t border-[#F0F0F0] bg-white px-6 py-3 text-sm text-[#8C8C8C]">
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
                  className="h-8 min-w-8 rounded-md p-0"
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

      {showResourceDrawer && selectedGroup && (
        <WorkspaceAccessDrawer
          isOpen={showResourceDrawer}
          subjectType="group"
          subjectId={selectedGroup.id}
          subjectName={selectedGroup.name}
          onClose={() => {
            setShowResourceDrawer(false);
            setSelectedGroup(null);
          }}
          onSuccess={() => {
            void loadGroups(pageNumber, searchApplied || undefined, {
              fullPageLoading: false,
            });
          }}
        />
      )}

      {showEditDrawer && selectedGroup && (
        <EditUserGroupDrawer
          isOpen={showEditDrawer}
          group={selectedGroup}
          onClose={() => {
            setShowEditDrawer(false);
            setSelectedGroup(null);
          }}
          onSuccess={(message) => {
            toast.success(message ?? "用户组更新成功");
            // 编辑保存后保持抽屉打开，不退出到用户组管理界面
          }}
        />
      )}

      {showCreateDrawer && (
        <CreateUserGroupModal
          isOpen={showCreateDrawer}
          onClose={() => setShowCreateDrawer(false)}
          onSuccess={() => {
            toast.success("用户组创建成功");
            setShowCreateDrawer(false);
            void reloadGroupsWithOverlay();
          }}
        />
      )}
    </div>
  );
};

export default UserGroupPanel;
