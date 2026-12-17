import React, { useCallback, useState } from "react";
import { AgentSquare } from "../components/AgentSquare";
import { ModelSquare } from "../components/ModelSquare";
import { PageGradientBanner } from "../components/PageGradientBanner";
import { ResourceListToolbar } from "../components/ResourceListToolbar";
import { useWorkspace } from "../contexts/WorkspaceContext";
import { updateSquareTotal } from "./squareState";

type SquareTab = "agent" | "model";

const TABS: { id: SquareTab; label: string }[] = [
  { id: "agent", label: "Agent" },
  { id: "model", label: "模型连接" },
];

export const Square: React.FC = () => {
  const [tab, setTab] = useState<SquareTab>("agent");
  const [searchKeyword, setSearchKeyword] = useState("");
  const [refreshKey, setRefreshKey] = useState(0);
  const [loadingByTab, setLoadingByTab] = useState<Record<SquareTab, boolean>>({
    agent: true,
    model: true,
  });
  const [totals, setTotals] = useState<Record<SquareTab, number | null>>({
    agent: null,
    model: null,
  });
  const { currentWorkspaceId } = useWorkspace();

  const refresh = useCallback(() => setRefreshKey((value) => value + 1), []);
  const handleAgentLoadingChange = useCallback((loading: boolean) => {
    setLoadingByTab((value) => ({ ...value, agent: loading }));
  }, []);
  const handleModelLoadingChange = useCallback((loading: boolean) => {
    setLoadingByTab((value) => ({ ...value, model: loading }));
  }, []);
  const handleAgentTotalChange = useCallback(
    (total: number) =>
      setTotals((value) => updateSquareTotal(value, "agent", total)),
    [],
  );
  const handleModelTotalChange = useCallback(
    (total: number) =>
      setTotals((value) => updateSquareTotal(value, "model", total)),
    [],
  );

  return (
    <div className="h-[calc(100vh-8rem)] flex flex-col p-5 md:p-6">
      <PageGradientBanner
        breadcrumb="FunAgent / 广场"
        title="广场"
        description="查看当前工作空间内可用的 Agent 与模型连接"
      />
      <div className="mb-4">
        <nav className="inline-flex items-center gap-0.5 rounded-lg bg-gray-100 p-[0.275rem]">
          {TABS.map((item) => (
            <button
              key={item.id}
              type="button"
              className={`rounded-md px-3 py-1.5 text-sm font-medium transition-all ${
                tab === item.id
                  ? "bg-white text-gray-900 shadow-sm ring-1 ring-gray-900/15"
                  : "text-gray-700 hover:text-gray-900"
              }`}
              onClick={() => {
                setTab(item.id);
                setSearchKeyword("");
              }}
            >
              {item.label}
              {totals[item.id] != null && (
                <span className="ml-1.5 rounded-full bg-gray-200 px-1.5 py-0.5 text-[11px]">
                  {totals[item.id]}
                </span>
              )}
            </button>
          ))}
        </nav>
      </div>
      <ResourceListToolbar
        searchValue={searchKeyword}
        onSearchChange={setSearchKeyword}
        searchPlaceholder={tab === "agent" ? "搜索 Agent" : "搜索模型连接"}
        onRefresh={refresh}
        refreshing={loadingByTab[tab]}
        disabled={!currentWorkspaceId}
      />
      <div className="flex-1 overflow-hidden">
        {tab === "agent" ? (
          <AgentSquare
            searchKeyword={searchKeyword}
            workspaceId={currentWorkspaceId}
            onTotalChange={handleAgentTotalChange}
            onLoadingChange={handleAgentLoadingChange}
            refreshKey={refreshKey}
          />
        ) : (
          <ModelSquare
            searchKeyword={searchKeyword}
            workspaceId={currentWorkspaceId}
            onTotalChange={handleModelTotalChange}
            onLoadingChange={handleModelLoadingChange}
            refreshKey={refreshKey}
          />
        )}
      </div>
    </div>
  );
};
