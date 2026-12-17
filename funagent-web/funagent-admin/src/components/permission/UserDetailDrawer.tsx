import React, { useCallback, useEffect, useState } from "react";
import { Ban, CheckCircle2, Loader2, X } from "lucide-react";
import { Button } from "../ui/button";
import { getUserDetail, type UserItem } from "../../services/permission";

interface UserDetailDrawerProps {
  isOpen: boolean;
  user: UserItem | null;
  onClose: () => void;
}

function formatDateTime(value?: string): string {
  if (!value) return "—";
  const date = new Date(value);
  return Number.isNaN(date.getTime())
    ? value
    : date.toLocaleString("zh-CN", { dateStyle: "short", timeStyle: "short" });
}

const UserDetailDrawer: React.FC<UserDetailDrawerProps> = ({
  isOpen,
  user,
  onClose,
}) => {
  const [detail, setDetail] = useState<UserItem | null>(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const load = useCallback(async () => {
    if (!user?.id) return;
    setLoading(true);
    setError(null);
    try {
      setDetail(await getUserDetail(user.id));
    } catch (caught) {
      setError(caught instanceof Error ? caught.message : "加载用户详情失败");
    } finally {
      setLoading(false);
    }
  }, [user?.id]);

  useEffect(() => {
    if (!isOpen) {
      setDetail(null);
      return;
    }
    void load();
  }, [isOpen, load]);

  if (!isOpen || !user) return null;
  const value = detail ?? user;

  return (
    <div className="fixed inset-0 z-50 overflow-hidden">
      <div className="absolute inset-0 bg-black/50" onClick={onClose} />
      <aside className="absolute right-0 top-0 flex h-full w-full max-w-[640px] flex-col bg-white shadow-xl">
        <header className="flex items-center justify-between border-b border-gray-200 px-6 py-4">
          <div>
            <h3 className="text-base font-semibold text-gray-950">用户详情</h3>
            <p className="mt-1 text-sm text-gray-500">
              这里只展示本地用户基本信息；授权与配额通过独立入口维护。
            </p>
          </div>
          <Button variant="ghost" size="sm" onClick={onClose} aria-label="关闭">
            <X className="h-4 w-4" />
          </Button>
        </header>
        <main className="flex-1 overflow-y-auto p-6">
          {loading ? (
            <div className="flex justify-center py-16 text-gray-500">
              <Loader2 className="mr-2 h-5 w-5 animate-spin" />加载中...
            </div>
          ) : error ? (
            <div className="space-y-3 rounded-lg border border-red-200 bg-red-50 p-4 text-sm text-red-700">
              <p>{error}</p>
              <Button size="sm" variant="outline" onClick={() => void load()}>重试</Button>
            </div>
          ) : (
            <dl className="grid grid-cols-1 gap-5 rounded-lg border border-gray-200 p-5 sm:grid-cols-2">
              <Field label="用户名" value={value.name} />
              <Field label="邮箱" value={value.email} />
              <Field label="所属用户组" value={value.group} />
              <div>
                <dt className="text-xs text-gray-500">账号状态</dt>
                <dd className="mt-1 flex items-center gap-1 text-sm text-gray-900">
                  {value.status === "active" ? (
                    <><CheckCircle2 className="h-4 w-4 text-green-600" />已启用</>
                  ) : (
                    <><Ban className="h-4 w-4 text-amber-600" />已禁用</>
                  )}
                </dd>
              </div>
              <Field label="创建时间" value={formatDateTime(value.createdAt)} />
              <Field label="最后登录时间" value={formatDateTime(value.lastLogin)} />
            </dl>
          )}
        </main>
        <footer className="flex justify-end border-t border-gray-200 px-6 py-4">
          <Button onClick={onClose}>关闭</Button>
        </footer>
      </aside>
    </div>
  );
};

const Field: React.FC<{ label: string; value?: string }> = ({ label, value }) => (
  <div>
    <dt className="text-xs text-gray-500">{label}</dt>
    <dd className="mt-1 break-all text-sm text-gray-900">{value || "—"}</dd>
  </div>
);

export default UserDetailDrawer;
