import React, { useCallback, useState } from "react";
import { BookOpen, FileText, Trash2 } from "lucide-react";
import { useNavigate } from "react-router-dom";
import {
  deleteKnowledgeBase,
  listKnowledgeBases,
} from "../../api/nativeKnowledgeBases";
import type { KnowledgeBaseResult } from "../../api/dto/knowledgeBase";
import { ApiError } from "../../api/client";
import { useWorkspace } from "../../contexts/WorkspaceContext";
import { useAlert } from "../../contexts/AlertContext";
import { errorToModalOptions } from "../../contexts/ErrorModalContext";
import { useScopedRequestGuard } from "../../hooks/useScopedRequestGuard";
import { useKnowledgeCursor } from "../../hooks/useKnowledgeCursor";
import { ResourceListToolbar } from "../ResourceListToolbar";
import { Button } from "../ui/button";
import { Card } from "../ui/card";
import {
  CursorPager,
  dateText,
  LastError,
  LoadState,
  Status,
} from "./KnowledgeUi";

export const NativeKnowledgeBases: React.FC = () => {
  const { currentWorkspaceId: workspaceId } = useWorkspace();
  const navigate = useNavigate();
  const alerts = useAlert();
  const guard = useScopedRequestGuard(workspaceId ?? "");
  const [search, setSearch] = useState("");
  const [deleting, setDeleting] = useState(false);
  const fetchPage = useCallback(
    (nextToken?: string) =>
      workspaceId
        ? listKnowledgeBases(workspaceId, { maxResults: 30, nextToken })
        : Promise.resolve({ items: [] }),
    [workspaceId],
  );
  const cursor = useKnowledgeCursor(workspaceId ?? "", fetchPage);
  const items = (cursor.page.items ?? []).filter((item) =>
    `${item.name} ${item.description ?? ""}`
      .toLowerCase()
      .includes(search.trim().toLowerCase()),
  );
  const remove = (item: KnowledgeBaseResult) => {
    const valid = guard();
    alerts.showConfirm({
      title: "删除知识库",
      message: `确定删除「${item.name}」及其中的文档和分片吗？请先停止并删除该知识库的外部来源。此操作不可恢复。`,
      type: "danger",
      onCancel: alerts.closeConfirm,
      onConfirm: async () => {
        if (!valid()) {
          alerts.closeConfirm();
          return;
        }
        setDeleting(true);
        alerts.updateConfirmState({ confirmLoading: true });
        try {
          const result = await deleteKnowledgeBase(
            workspaceId!,
            item.knowledgeBaseId!,
          );
          if (result.status === "DeleteFailed")
            throw new ApiError(result.lastError?.message ?? result.status, {
              code: result.lastError?.code,
            });
          alerts.closeConfirm();
          if (valid()) {
            alerts.showSuccess(
              result.status === "Deleted" ? "知识库已删除" : "知识库删除处理中",
            );
            await cursor.load();
          }
        } catch (e) {
          alerts.closeConfirm();
          if (valid()) {
            const opts = errorToModalOptions(e);
            if (opts) alerts.showError(opts);
          }
        } finally {
          if (valid()) setDeleting(false);
        }
      },
    });
  };
  return (
    <div className="flex min-h-0 flex-1 flex-col">
      <ResourceListToolbar
        searchValue={search}
        onSearchChange={setSearch}
        searchPlaceholder="搜索本页知识库"
        onRefresh={() => void cursor.load()}
        refreshing={cursor.loading}
        disabled={!workspaceId}
        createAction={{
          label: "创建知识库",
          onClick: () => navigate("/knowledge-bases/native/create"),
        }}
      />
      <div className="min-h-0 flex-1 overflow-y-auto">
        <LoadState
          loading={cursor.loading}
          error={cursor.error}
          empty={
            !workspaceId
              ? "请先选择工作空间"
              : items.length
                ? undefined
                : "当前页暂无可用的知识库"
          }
        >
          <div className="grid grid-cols-1 gap-4 md:grid-cols-2 xl:grid-cols-3">
            {items.map((item) => (
              <Card
                key={item.knowledgeBaseId}
                className="rounded-2xl border border-gray-200/80 bg-white p-5"
              >
                <div className="flex items-start justify-between gap-3">
                  <div className="flex min-w-0 gap-3">
                    <div className="rounded-xl bg-emerald-50 p-2.5 text-emerald-700">
                      <BookOpen className="h-5 w-5" />
                    </div>
                    <div className="min-w-0">
                      <h3 className="truncate text-lg font-semibold">
                        {item.name}
                      </h3>
                      <p className="mt-1 text-xs text-gray-400">
                        更新于 {dateText(item.updatedAt)}
                      </p>
                    </div>
                  </div>
                  <Status value={item.status} />
                </div>
                <p className="mt-4 line-clamp-2 min-h-10 text-sm text-gray-500">
                  {item.description || "暂无描述"}
                </p>
                <div className="mt-4 flex flex-wrap gap-2 text-xs text-gray-500">
                  <span className="rounded-md bg-gray-50 px-2 py-1">
                    {item.embeddingModel}
                  </span>
                  <span className="rounded-md bg-gray-50 px-2 py-1">
                    {item.embeddingDimension} 维
                  </span>
                </div>
                <LastError value={item.lastError} />
                <div className="mt-4 flex justify-end gap-2 border-t border-gray-100 pt-3">
                  <Button
                    variant="outline"
                    size="sm"
                    onClick={() =>
                      navigate(
                        `/knowledge-bases/native/${encodeURIComponent(item.knowledgeBaseId!)}`,
                      )
                    }
                  >
                    <FileText className="mr-1 h-3.5 w-3.5" />
                    详情
                  </Button>
                  <Button
                    variant="outline"
                    size="sm"
                    className="text-red-600 hover:text-red-700"
                    disabled={deleting || item.status === "Deleting"}
                    onClick={() => remove(item)}
                  >
                    <Trash2 className="mr-1 h-3.5 w-3.5" />
                    删除
                  </Button>
                </div>
              </Card>
            ))}
          </div>
        </LoadState>
      </div>
      <CursorPager
        index={cursor.index}
        total={cursor.page.totalCount}
        hasNext={Boolean(cursor.page.nextToken)}
        loading={cursor.loading}
        onPrevious={cursor.previous}
        onNext={cursor.next}
      />
    </div>
  );
};
