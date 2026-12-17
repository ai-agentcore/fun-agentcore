import React, { useEffect, useState } from "react";
import { Loader2, ShieldCheck, Users, X } from "lucide-react";
import { toast } from "sonner";
import { Button } from "../ui/button";
import { Input } from "../ui/input";
import { createUserGroup } from "../../services/permission";

interface CreateUserGroupModalProps {
  isOpen: boolean;
  onClose: () => void;
  onSuccess: () => void;
}

const CreateUserGroupModal: React.FC<CreateUserGroupModalProps> = ({
  isOpen,
  onClose,
  onSuccess,
}) => {
  const [name, setName] = useState("");
  const [description, setDescription] = useState("");
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (!isOpen) return;
    setName("");
    setDescription("");
    setError(null);
  }, [isOpen]);

  const submit = async () => {
    if (!name.trim()) {
      setError("用户组名称不能为空");
      return;
    }
    setSubmitting(true);
    setError(null);
    try {
      await createUserGroup({
        name: name.trim(),
        description: description.trim(),
      });
      toast.success("用户组创建成功");
      onSuccess();
      onClose();
    } catch (caught) {
      const message =
        caught instanceof Error ? caught.message : "创建用户组失败";
      setError(message);
      toast.error(message);
    } finally {
      setSubmitting(false);
    }
  };

  if (!isOpen) return null;

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/35 p-4">
      <div className="w-full max-w-[560px] overflow-hidden rounded-xl bg-white shadow-2xl">
        <header className="flex items-center justify-between border-b border-[#E8E8E8] px-6 py-4">
          <div>
            <h2 className="text-lg font-semibold text-[#151517]">创建用户组</h2>
            <p className="mt-1 text-sm text-[#747476]">
              创建本地用户组基本信息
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
        <main className="space-y-5 p-6">
          <div className="rounded-lg border border-blue-100 bg-blue-50 px-4 py-3 text-sm text-blue-800">
            <ShieldCheck className="mr-2 inline h-4 w-4" />
            创建完成后，通过“工作空间、资源与配额”入口配置授权和配额。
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
              placeholder="请输入用户组名称"
              maxLength={128}
            />
          </label>
          <label className="block space-y-2">
            <span className="text-sm font-medium text-[#333333]">描述</span>
            <textarea
              value={description}
              onChange={(event) => setDescription(event.target.value)}
              placeholder="请输入描述"
              maxLength={512}
              rows={4}
              className="w-full resize-none rounded-lg border border-[#D9D9D9] px-3 py-2 text-sm outline-none focus:border-[#3265FF]"
            />
          </label>
        </main>
        <footer className="flex justify-end gap-2 border-t border-[#E8E8E8] px-6 py-4">
          <Button variant="outline" onClick={onClose}>
            取消
          </Button>
          <Button onClick={() => void submit()} disabled={submitting}>
            {submitting ? (
              <Loader2 className="mr-2 h-4 w-4 animate-spin" />
            ) : (
              <Users className="mr-2 h-4 w-4" />
            )}
            创建用户组
          </Button>
        </footer>
      </div>
    </div>
  );
};

export default CreateUserGroupModal;
