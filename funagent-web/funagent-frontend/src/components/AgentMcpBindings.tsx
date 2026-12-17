import React from "react";
import type { AgentCoreMcpServer } from "../api/agentCoreTools";
import {
  buildAgentMcpCatalog,
  toggleAgentMcpBinding,
} from "../utils/agentMcpBindings";

interface AgentMcpBindingsProps {
  servers: AgentCoreMcpServer[];
  values: string[];
  onChange: (values: string[]) => void;
}

export const AgentMcpBindings: React.FC<AgentMcpBindingsProps> = ({
  servers,
  values,
  onChange,
}) => {
  const { toolNames, knowledgeNames } = buildAgentMcpCatalog(servers, values);

  const renderList = (label: string, options: string[], emptyText: string) => (
    <section aria-label={`${label}配置`}>
      <div className="mb-2 flex items-center justify-between">
        <h3 className="text-sm font-medium text-gray-900">{label}</h3>
        <span className="text-xs text-gray-500">
          已选 {options.filter((name) => values.includes(name)).length}
        </span>
      </div>
      {options.length === 0 ? (
        <p className="rounded-lg border border-dashed border-gray-200 px-3 py-6 text-center text-xs text-gray-500">
          {emptyText}
        </p>
      ) : (
        <div className="max-h-56 space-y-1 overflow-y-auto rounded-lg border border-gray-200 p-2">
          {options.map((name) => (
            <label
              key={name}
              className="flex cursor-pointer items-center gap-2 rounded-md px-2 py-2 text-sm hover:bg-gray-50"
            >
              <input
                type="checkbox"
                aria-label={`${label}：${name}`}
                checked={values.includes(name)}
                onChange={(event) =>
                  onChange(
                    toggleAgentMcpBinding(values, name, event.target.checked),
                  )
                }
                className="h-4 w-4 rounded border-gray-300 text-indigo-600"
              />
              <span className="min-w-0 flex-1 truncate" title={name}>
                {name}
              </span>
            </label>
          ))}
        </div>
      )}
    </section>
  );

  return (
    <div className="space-y-4">
      {renderList("工具", toolNames, "当前工作空间没有可用工具")}
      <div>
        {renderList("知识库", knowledgeNames, "当前工作空间没有可用知识库连接")}
        <p className="mt-2 text-xs leading-5 text-gray-500">
          知识库通过工具接入，两个区域的勾选状态同步。
        </p>
      </div>
    </div>
  );
};
