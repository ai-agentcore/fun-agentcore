import React, { useCallback, useEffect, useMemo, useState } from "react";
import { FileText, Lightbulb, RefreshCw, Trash2 } from "lucide-react";
import {
  listAgentCoreSkills,
  type AgentCoreSkillSummary,
} from "../api/agentCoreTools";
import { Button } from "../components/ui/button";
import { Card } from "../components/ui/card";
import { AgentCoreSkillDetailDrawer } from "../components/AgentCoreSkillDetailDrawer";
import { PageGradientBanner } from "../components/PageGradientBanner";
import { ResourceListToolbar } from "../components/ResourceListToolbar";
import { useWorkspace } from "../contexts/WorkspaceContext";
import { useScopedRequestGuard } from "../hooks/useScopedRequestGuard";
import { deleteAgentCoreSkill } from "../api/agentCoreSkills";
import { SkillCreateDialog } from "../components/SkillCreateDialog";
import { useResourceDeletion } from "../hooks/useResourceDeletion";

function skillTags(item: AgentCoreSkillSummary): string[] {
  if (typeof item.bizTags !== "string" || !item.bizTags.trim()) return [];
  try {
    const parsed = JSON.parse(item.bizTags) as unknown;
    return Array.isArray(parsed) ? parsed.map(String) : [];
  } catch {
    return [];
  }
}

export const Skills: React.FC = () => {
  const { currentWorkspaceId: workspaceId } = useWorkspace();
  const [items, setItems] = useState<AgentCoreSkillSummary[]>([]);
  const [searchKeyword, setSearchKeyword] = useState("");
  const [loading, setLoading] = useState(Boolean(workspaceId));
  const [error, setError] = useState<string | null>(null);
  const [selected, setSelected] = useState<AgentCoreSkillSummary | null>(null);
  const [createOpen, setCreateOpen] = useState(false);
  const beginRequest = useScopedRequestGuard(workspaceId ?? "");

  const load = useCallback(
    async (keepSelected = false) => {
      const isCurrent = beginRequest("skills");
      if (!workspaceId) {
        setItems([]);
        setSelected(null);
        setLoading(false);
        return;
      }
      setItems([]);
      if (!keepSelected) setSelected(null);
      setLoading(true);
      setError(null);
      try {
        const nextItems = await listAgentCoreSkills(workspaceId);
        if (isCurrent()) setItems(nextItems);
      } catch (reason) {
        if (isCurrent()) {
          setItems([]);
          setError(
            reason instanceof Error ? reason.message : "加载 Skill 失败",
          );
        }
      } finally {
        if (isCurrent()) setLoading(false);
      }
    },
    [beginRequest, workspaceId],
  );

  useEffect(() => {
    setCreateOpen(false);
    void load();
  }, [load]);

  const { confirmDelete, deletingId } = useResourceDeletion({
    workspaceId,
    resourceLabel: "Skill",
    deleteResource: deleteAgentCoreSkill,
    description: "将删除全部版本和草稿，此操作不可恢复。",
    onDeleted: async () => {
      setSelected(null);
      await load();
    },
  });

  const filteredItems = useMemo(() => {
    const keyword = searchKeyword.trim().toLowerCase();
    if (!keyword) return items;
    return items.filter((item) =>
      [item.name, item.description, item.owner, item.scope].some((value) =>
        value?.toLowerCase().includes(keyword),
      ),
    );
  }, [items, searchKeyword]);

  return (
    <div className="flex h-[calc(100vh-8rem)] flex-col p-5 md:p-6">
      <PageGradientBanner
        breadcrumb="FunAgent / Skill"
        title="Skill"
        description="创建、导入和管理当前工作空间中的 Skill"
      />

      <ResourceListToolbar
        searchValue={searchKeyword}
        onSearchChange={setSearchKeyword}
        searchPlaceholder="搜索 Skill"
        onRefresh={() => void load()}
        refreshing={loading}
        disabled={!workspaceId}
        createAction={{
          label: "创建 Skill",
          onClick: () => setCreateOpen(true),
        }}
      />

      <div className="min-h-0 flex-1 overflow-y-auto">
        {loading && (
          <div className="flex items-center justify-center gap-2 py-20 text-sm text-gray-500">
            <RefreshCw className="h-5 w-5 animate-spin" /> 加载中...
          </div>
        )}
        {!loading && error && (
          <div className="flex flex-col items-center justify-center gap-3 py-20">
            <p className="text-sm text-red-600">{error}</p>
            <Button variant="outline" onClick={() => void load()}>
              重试
            </Button>
          </div>
        )}
        {!loading && !error && !workspaceId && (
          <div className="py-20 text-center text-sm text-gray-500">
            请先选择工作空间
          </div>
        )}
        {!loading && !error && workspaceId && filteredItems.length === 0 && (
          <div className="py-20 text-center text-sm text-gray-500">
            当前工作空间暂无 Skill
          </div>
        )}
        {!loading && !error && filteredItems.length > 0 && (
          <div className="grid grid-cols-1 gap-4 md:grid-cols-2 lg:grid-cols-3">
            {filteredItems.map((item) => {
              const tags = skillTags(item);
              return (
                <Card
                  key={item.name}
                  className="rounded-2xl border border-gray-200/80 bg-white p-5"
                >
                  <div className="flex items-start justify-between gap-3">
                    <div className="flex min-w-0 items-start gap-3">
                      <div className="rounded-xl bg-amber-50 p-2.5 text-amber-700">
                        <Lightbulb className="h-5 w-5" />
                      </div>
                      <div className="min-w-0">
                        <h3 className="truncate text-lg font-semibold text-gray-900">
                          {item.name}
                        </h3>
                        <p className="mt-1 truncate text-xs text-gray-400">
                          {item.owner ?? "未知所有者"}
                        </p>
                      </div>
                    </div>
                    <span className="rounded-full bg-gray-100 px-2 py-1 text-xs text-gray-600">
                      {item.scope ?? "UNKNOWN"}
                    </span>
                  </div>
                  <p className="mt-4 line-clamp-2 min-h-10 text-sm text-gray-500">
                    {item.description?.trim() || "暂无描述"}
                  </p>
                  <div className="mt-4 flex flex-wrap gap-2 text-xs">
                    <span
                      className={`rounded-md px-2 py-1 ${item.enable === false ? "bg-gray-100 text-gray-500" : "bg-emerald-50 text-emerald-700"}`}
                    >
                      {item.enable === false ? "未启用" : "已启用"}
                    </span>
                    {item.draftMode && (
                      <span className="rounded-md bg-indigo-50 px-2 py-1 text-indigo-700">
                        {item.draftMode}
                      </span>
                    )}
                    {tags.slice(0, 3).map((tag) => (
                      <span
                        key={tag}
                        className="rounded-md bg-gray-100 px-2 py-1 text-gray-600"
                      >
                        {tag}
                      </span>
                    ))}
                  </div>
                  <div className="mt-4 flex justify-between border-t border-gray-100 pt-3 text-xs text-gray-400">
                    <span>在线版本 {item.onlineCnt ?? 0}</span>
                    <span>下载 {item.downloadCount ?? 0}</span>
                  </div>
                  <div className="mt-4 flex justify-end gap-2">
                    <Button
                      type="button"
                      variant="outline"
                      size="sm"
                      onClick={() => setSelected(item)}
                    >
                      <FileText className="mr-1 h-3.5 w-3.5" />
                      详情
                    </Button>
                    {item.writeable !== false && item.name && (
                      <Button
                        type="button"
                        variant="outline"
                        size="sm"
                        className="text-red-600 hover:text-red-700"
                        disabled={deletingId != null}
                        onClick={() => confirmDelete(item.name!)}
                      >
                        {deletingId === item.name ? (
                          <RefreshCw className="mr-1 h-3.5 w-3.5 animate-spin" />
                        ) : (
                          <Trash2 className="mr-1 h-3.5 w-3.5" />
                        )}
                        删除
                      </Button>
                    )}
                  </div>
                </Card>
              );
            })}
          </div>
        )}
      </div>

      {workspaceId && (
        <AgentCoreSkillDetailDrawer
          isOpen={selected != null}
          workspaceId={workspaceId}
          skill={selected}
          onClose={() => setSelected(null)}
          onChanged={() => load(true)}
          onDelete={(name) => confirmDelete(name)}
        />
      )}
      {workspaceId && createOpen && (
        <SkillCreateDialog
          key={workspaceId}
          workspaceId={workspaceId}
          onClose={() => setCreateOpen(false)}
          onCreated={async (name) => {
            await load();
            setSelected({ name });
          }}
        />
      )}
    </div>
  );
};
