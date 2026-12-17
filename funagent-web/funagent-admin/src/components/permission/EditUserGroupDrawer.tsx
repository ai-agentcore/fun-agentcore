import React, { useEffect, useState } from "react";
import { Loader2, ShieldCheck, X } from "lucide-react";
import { toast } from "sonner";
import { Button } from "../ui/button";
import { Input } from "../ui/input";
import { updateUserGroup } from "../../services/permission";

interface EditUserGroupDrawerProps {
  isOpen: boolean;
  group?: any;
  onClose: () => void;
  onSuccess: (message?: string) => void;
}

const EditUserGroupDrawer: React.FC<EditUserGroupDrawerProps> = ({
  isOpen,
  group,
  onClose,
  onSuccess,
}) => {
  const [name, setName] = useState("");
  const [description, setDescription] = useState("");
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (!isOpen) return;
    setName(group?.name ?? "");
    setDescription(group?.description ?? "");
    setError(null);
  }, [isOpen, group]);

  const submit = async () => {
    if (!group?.id || !name.trim()) {
      setError("用户组名称不能为空");
      return;
    }
    setSubmitting(true);
    setError(null);
    try {
      await updateUserGroup(group.id, {
        name: name.trim(),
        description: description.trim(),
        isDefault: group.isDefault,
      });
      toast.success("用户组基本信息已更新");
      onSuccess("用户组基本信息已更新");
      onClose();
    } catch (caught) {
      const message =
        caught instanceof Error ? caught.message : "保存用户组失败";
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
            <h2 className="text-lg font-semibold text-[#151517]">编辑用户组</h2>
            <p className="mt-1 text-sm text-[#747476]">只修改本地基本信息</p>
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
            工作空间、资源授权和创建配额请使用列表中的“权限与配额”入口。
          </div>
          {error && (
            <div className="rounded-lg border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700">
              {error}
            </div>
          )}
          <label className="block space-y-2">
            <span className="text-sm font-medium text-[#333333]">
              用户组名称 *
            </span>
            <Input
              value={name}
              onChange={(event) => setName(event.target.value)}
              maxLength={128}
            />
          </label>
          <label className="block space-y-2">
            <span className="text-sm font-medium text-[#333333]">描述</span>
            <textarea
              value={description}
              onChange={(event) => setDescription(event.target.value)}
              rows={4}
              maxLength={512}
              className="w-full resize-none rounded-lg border border-[#D9D9D9] px-3 py-2 text-sm outline-none focus:border-[#3265FF]"
            />
          </label>
        </main>
        <footer className="flex justify-end gap-2 border-t border-[#E8E8E8] px-6 py-4">
          <Button variant="outline" onClick={onClose}>
            取消
          </Button>
          <Button onClick={() => void submit()} disabled={submitting}>
            {submitting && <Loader2 className="mr-2 h-4 w-4 animate-spin" />}
            保存基本信息
          </Button>
        </footer>
      </div>
    </div>
  );
};

export default EditUserGroupDrawer;
