import React, { useEffect, useState } from "react";
import { Loader2, ShieldCheck, UserPlus, X } from "lucide-react";
import { toast } from "sonner";
import { Button } from "../ui/button";
import { Input } from "../ui/input";
import {
  createUser,
  listUserGroups,
  toggleUserStatus,
  updateUser,
  type UserGroupItem,
} from "../../services/permission";

interface EditUserDrawerProps {
  isOpen: boolean;
  user?: any;
  onClose: () => void;
  onSuccess: () => void;
}

const EditUserDrawer: React.FC<EditUserDrawerProps> = ({
  isOpen,
  user,
  onClose,
  onSuccess,
}) => {
  const isCreateMode = !user;
  const [groups, setGroups] = useState<UserGroupItem[]>([]);
  const [loadingGroups, setLoadingGroups] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [form, setForm] = useState({
    name: "",
    email: "",
    userGroupId: "",
    initialPassword: "",
    status: "active" as "active" | "disabled",
  });

  useEffect(() => {
    if (!isOpen) return;
    setError(null);
    setForm({
      name: user?.name ?? "",
      email: user?.email ?? "",
      userGroupId: user?.userGroupId ?? "",
      initialPassword: "",
      status: user?.status === "disabled" ? "disabled" : "active",
    });
    setLoadingGroups(true);
    void listUserGroups({ withResourcePermissions: false })
      .then((items) => {
        setGroups(items);
        setForm((current) => ({
          ...current,
          userGroupId:
            current.userGroupId ||
            items.find((group) => group.name === user?.group)?.id ||
            items.find((group) => group.isDefault)?.id ||
            items[0]?.id ||
            "",
        }));
      })
      .catch((caught) =>
        setError(caught instanceof Error ? caught.message : "加载用户组失败"),
      )
      .finally(() => setLoadingGroups(false));
  }, [isOpen, user]);

  const submit = async () => {
    if (!form.name.trim() || !form.email.trim() || !form.userGroupId) {
      setError("用户名、邮箱和用户组均为必填项");
      return;
    }
    setSubmitting(true);
    setError(null);
    try {
      if (isCreateMode) {
        const userId = await createUser({
          name: form.name.trim(),
          email: form.email.trim(),
          group: form.userGroupId,
          initialPassword: form.initialPassword.trim() || undefined,
        });
        if (userId && form.status === "disabled") {
          await toggleUserStatus(userId, "active");
        }
      } else {
        await updateUser(user.id, {
          name: form.name.trim(),
          email: form.email.trim(),
          group: form.userGroupId,
        });
        if (form.status !== user.status) {
          await toggleUserStatus(user.id, user.status);
        }
      }
      toast.success(isCreateMode ? "用户创建成功" : "用户基本信息已更新");
      onSuccess();
      onClose();
    } catch (caught) {
      const message = caught instanceof Error ? caught.message : "保存用户失败";
      setError(message);
      toast.error(message);
    } finally {
      setSubmitting(false);
    }
  };

  if (!isOpen) return null;

  return (
    <div className="fixed inset-0 z-50 flex justify-end bg-black/35">
      <div className="flex h-full w-full max-w-[560px] flex-col bg-white shadow-2xl">
        <header className="flex items-center justify-between border-b border-[#E8E8E8] px-6 py-4">
          <div>
            <h2 className="text-lg font-semibold text-[#151517]">
              {isCreateMode ? "新建用户" : "编辑用户"}
            </h2>
            <p className="mt-1 text-sm text-[#747476]">
              这里只维护用户基本信息；工作空间、资源授权和配额在独立入口配置。
            </p>
          </div>
          <button
            type="button"
            onClick={onClose}
            className="rounded-lg p-2 text-[#747476] hover:bg-[#F5F5F5]"
            aria-label="关闭"
          >
            <X className="h-5 w-5" />
          </button>
        </header>

        <main className="flex-1 space-y-5 overflow-y-auto p-6">
          <div className="rounded-lg border border-blue-100 bg-blue-50 px-4 py-3 text-sm text-blue-800">
            <ShieldCheck className="mr-2 inline h-4 w-4" />
            用户必须归属一个用户组。创建后可在列表的“工作空间、资源与配额”中追加直接授权。
          </div>
          {error && (
            <div className="rounded-lg border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700">
              {error}
            </div>
          )}
          <label className="block space-y-2">
            <span className="text-sm font-medium text-[#333333]">用户名 *</span>
            <Input
              value={form.name}
              onChange={(event) =>
                setForm((current) => ({ ...current, name: event.target.value }))
              }
              placeholder="请输入用户名"
            />
          </label>
          <label className="block space-y-2">
            <span className="text-sm font-medium text-[#333333]">邮箱 *</span>
            <Input
              type="email"
              value={form.email}
              disabled={!isCreateMode}
              onChange={(event) =>
                setForm((current) => ({
                  ...current,
                  email: event.target.value,
                }))
              }
              placeholder="name@example.com"
            />
            {!isCreateMode && (
              <p className="text-xs text-[#8C8C8C]">
                现有 API 不支持修改邮箱。
              </p>
            )}
          </label>
          <label className="block space-y-2">
            <span className="text-sm font-medium text-[#333333]">用户组 *</span>
            <select
              value={form.userGroupId}
              disabled={loadingGroups}
              onChange={(event) =>
                setForm((current) => ({
                  ...current,
                  userGroupId: event.target.value,
                }))
              }
              className="w-full rounded-lg border border-[#D9D9D9] bg-white px-3 py-2 text-sm disabled:bg-[#F5F5F5]"
            >
              <option value="">请选择用户组</option>
              {groups.map((group) => (
                <option key={group.id} value={group.id}>
                  {group.name}
                  {group.isDefault ? "（默认）" : ""}
                </option>
              ))}
            </select>
          </label>
          {isCreateMode && (
            <label className="block space-y-2">
              <span className="text-sm font-medium text-[#333333]">
                初始密码
              </span>
              <Input
                type="password"
                value={form.initialPassword}
                onChange={(event) =>
                  setForm((current) => ({
                    ...current,
                    initialPassword: event.target.value,
                  }))
                }
                placeholder="留空则不设置"
              />
            </label>
          )}
          <label className="block space-y-2">
            <span className="text-sm font-medium text-[#333333]">状态</span>
            <select
              value={form.status}
              onChange={(event) =>
                setForm((current) => ({
                  ...current,
                  status: event.target.value as "active" | "disabled",
                }))
              }
              className="w-full rounded-lg border border-[#D9D9D9] bg-white px-3 py-2 text-sm"
            >
              <option value="active">已启用</option>
              <option value="disabled">已禁用</option>
            </select>
          </label>
        </main>

        <footer className="flex justify-end gap-2 border-t border-[#E8E8E8] px-6 py-4">
          <Button variant="outline" onClick={onClose}>
            取消
          </Button>
          <Button
            onClick={() => void submit()}
            disabled={submitting || loadingGroups || groups.length === 0}
          >
            {submitting ? (
              <Loader2 className="mr-2 h-4 w-4 animate-spin" />
            ) : (
              <UserPlus className="mr-2 h-4 w-4" />
            )}
            {isCreateMode ? "创建用户" : "保存基本信息"}
          </Button>
        </footer>
      </div>
    </div>
  );
};

export default EditUserDrawer;
