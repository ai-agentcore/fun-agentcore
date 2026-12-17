import { useRef, useState } from "react";
import { useAlert } from "../contexts/AlertContext";
import { errorToModalOptions } from "../contexts/ErrorModalContext";
import { useScopedRequestGuard } from "./useScopedRequestGuard";

export function useResourceDeletion({
  workspaceId,
  resourceLabel,
  deleteResource,
  onDeleted,
  scopeKey = "",
  description = "此操作不可恢复。",
}: {
  workspaceId?: string | null;
  resourceLabel: string;
  scopeKey?: string;
  deleteResource: (workspaceId: string, id: string) => Promise<void>;
  onDeleted: (id: string) => void | Promise<void>;
  description?: string;
}) {
  const {
    showConfirm,
    closeConfirm,
    updateConfirmState,
    showError,
    showSuccess,
  } = useAlert();
  const [deletingId, setDeletingId] = useState<string | null>(null);
  const pending = useRef(false);
  const beginRequest = useScopedRequestGuard(
    `${workspaceId ?? ""}:${scopeKey}`,
  );

  const confirmDelete = (id: string, name = id) => {
    if (!workspaceId || !id || pending.current) return;
    const isCurrent = beginRequest();
    showConfirm({
      title: `删除${resourceLabel}`,
      message: `确定删除「${name}」吗？${description}`,
      type: "danger",
      confirmText: "删除",
      cancelText: "取消",
      onCancel: closeConfirm,
      onConfirm: async () => {
        if (pending.current) return;
        if (!isCurrent()) {
          closeConfirm();
          showError({ message: "页面或工作空间已切换，请重新操作" });
          return;
        }
        pending.current = true;
        setDeletingId(id);
        updateConfirmState({ confirmLoading: true });
        try {
          await deleteResource(workspaceId, id);
          closeConfirm();
          if (isCurrent()) {
            showSuccess(`${resourceLabel}删除成功`);
            await onDeleted(id);
          }
        } catch (reason) {
          closeConfirm();
          if (isCurrent()) {
            const options = errorToModalOptions(reason);
            if (options) showError(options);
          }
        } finally {
          pending.current = false;
          setDeletingId(null);
        }
      },
    });
  };
  return { confirmDelete, deletingId };
}
