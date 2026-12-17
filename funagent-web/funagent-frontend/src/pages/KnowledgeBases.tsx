import React from "react";
import { useSearchParams } from "react-router-dom";
import { PageGradientBanner } from "../components/PageGradientBanner";
import { useWorkspace } from "../contexts/WorkspaceContext";
import { KnowledgeBaseConnections } from "./KnowledgeBaseConnections";
import { NativeKnowledgeBases } from "../components/knowledge/NativeKnowledgeBases";

export const KnowledgeBases: React.FC = () => {
  const [params, setParams] = useSearchParams();
  const connections = params.get("tab") === "connections";
  const { currentWorkspaceId } = useWorkspace();
  return (
    <div className="flex h-full flex-col p-5 md:p-6">
      <PageGradientBanner
        breadcrumb="FunAgent / 知识库"
        title="知识库"
        description="管理知识库文档，或连接已有知识库"
      />
      <div
        role="tablist"
        aria-label="知识库类型"
        className="mb-5 flex shrink-0 gap-6 border-b border-gray-200"
      >
        {[
          { id: "native", label: "知识库" },
          { id: "connections", label: "知识库连接" },
        ].map((tab) => (
          <button
            key={tab.id}
            type="button"
            role="tab"
            aria-selected={connections === (tab.id === "connections")}
            onClick={() =>
              setParams(tab.id === "connections" ? { tab: "connections" } : {})
            }
            className={`border-b-2 px-1 pb-3 text-sm font-medium ${connections === (tab.id === "connections") ? "border-gray-900 text-gray-900" : "border-transparent text-gray-500 hover:text-gray-900"}`}
          >
            {tab.label}
          </button>
        ))}
      </div>
      {connections ? (
        <KnowledgeBaseConnections key={`connections:${currentWorkspaceId}`} />
      ) : (
        <NativeKnowledgeBases key={`native:${currentWorkspaceId}`} />
      )}
    </div>
  );
};
