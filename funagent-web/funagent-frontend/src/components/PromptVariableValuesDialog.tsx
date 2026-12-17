import React, { useState } from "react";
import { X } from "lucide-react";
import type { ManagedAgentResult } from "../api/dto/agentcore";
import { Button } from "./ui/button";
import { Input } from "./ui/input";

interface Props {
  variables: NonNullable<ManagedAgentResult["promptVariables"]>;
  values: Record<string, string>;
  onSave: (values: Record<string, string>) => void;
  onClose: () => void;
}

/** Same per-run override interaction as the AgentCore console. */
export function PromptVariableValuesDialog({
  variables,
  values,
  onSave,
  onClose,
}: Props) {
  const [draft, setDraft] = useState<Record<string, string>>(() =>
    Object.fromEntries(
      variables
        .filter((item) => item.name)
        .map((item) => [item.name!, values[item.name!] ?? ""]),
    ),
  );
  return (
    <div
      role="dialog"
      aria-modal="true"
      aria-labelledby="prompt-variable-values-title"
      className="fixed inset-0 z-[80] flex items-center justify-center bg-black/40 p-4"
      onKeyDown={(event) => {
        if (event.key === "Escape") onClose();
      }}
    >
      <div className="flex max-h-[85vh] w-full max-w-4xl flex-col rounded-xl bg-white shadow-xl">
        <div className="flex items-center justify-between border-b px-6 py-4">
          <div>
            <h3
              id="prompt-variable-values-title"
              className="text-lg font-semibold text-gray-900"
            >
              提示词变量
            </h3>
            <p className="mt-1 text-sm text-gray-500">
              配置本次对话使用的变量值，留空时使用 Agent 默认值。
            </p>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="关闭提示词变量"
            className="rounded-lg p-2 text-gray-500 hover:bg-gray-100"
          >
            <X className="h-5 w-5" />
          </button>
        </div>
        <div className="overflow-auto p-6">
          <table className="w-full min-w-[640px] text-left text-sm">
            <thead className="bg-gray-50 text-gray-600">
              <tr>
                {["变量名", "说明", "默认值", "变量值"].map((label) => (
                  <th key={label} className="w-1/4 px-3 py-3 font-medium">
                    {label}
                  </th>
                ))}
              </tr>
            </thead>
            <tbody>
              {variables
                .filter((item) => item.name)
                .map((variable) => (
                  <tr key={variable.name} className="border-b border-gray-100">
                    <td className="break-all px-3 py-3 font-mono">
                      {variable.name}
                    </td>
                    <td className="break-words px-3 py-3 text-gray-500">
                      {variable.description || "—"}
                    </td>
                    <td className="break-words px-3 py-3 text-gray-500">
                      {variable.defaultValue || "空字符串"}
                    </td>
                    <td className="px-3 py-3">
                      <Input
                        value={draft[variable.name!] ?? ""}
                        placeholder="使用默认值"
                        aria-label={`变量 ${variable.name} 的值`}
                        onChange={(event) =>
                          setDraft((current) => ({
                            ...current,
                            [variable.name!]: event.target.value,
                          }))
                        }
                      />
                    </td>
                  </tr>
                ))}
            </tbody>
          </table>
        </div>
        <div className="flex justify-end gap-2 border-t px-6 py-4">
          <Button variant="outline" onClick={onClose}>
            取消
          </Button>
          <Button
            onClick={() => {
              onSave(draft);
              onClose();
            }}
          >
            保存
          </Button>
        </div>
      </div>
    </div>
  );
}
