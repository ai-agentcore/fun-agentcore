import React from "react";
import { Plus, Trash2 } from "lucide-react";
import type { EnvironmentVariableDraft } from "../utils/agentEnvironment";
import { Button } from "./ui/button";
import { Input } from "./ui/input";

interface Props {
  variables: EnvironmentVariableDraft[];
  onChange: (variables: EnvironmentVariableDraft[]) => void;
}

export function EnvironmentVariablesEditor({ variables, onChange }: Props) {
  const update = (id: string, field: "name" | "value", value: string) =>
    onChange(
      variables.map((item) =>
        item.id === id ? { ...item, [field]: value } : item,
      ),
    );

  return (
    <section aria-label="环境变量">
      <div className="flex items-center justify-between gap-3">
        <div>
          <h3 className="text-sm font-medium text-gray-900">环境变量</h3>
          <p className="mt-1 text-xs text-gray-500">
            设置容器运行时使用的变量。
          </p>
        </div>
        <Button
          type="button"
          variant="outline"
          size="sm"
          onClick={() =>
            onChange([
              ...variables,
              {
                id:
                  typeof crypto !== "undefined" && "randomUUID" in crypto
                    ? crypto.randomUUID()
                    : `${Date.now()}-${Math.random()}`,
                name: "",
                value: "",
              },
            ])
          }
        >
          <Plus className="mr-1 h-4 w-4" /> 添加变量
        </Button>
      </div>
      {!variables.length ? (
        <p className="mt-3 rounded-lg border border-dashed border-gray-200 px-3 py-5 text-center text-xs text-gray-500">
          暂未配置环境变量
        </p>
      ) : (
        <div className="mt-3 space-y-2">
          {variables.map((item, index) => (
            <div
              key={item.id}
              className="grid grid-cols-[minmax(0,1fr)_minmax(0,2fr)_auto] items-center gap-3"
            >
              <Input
                value={item.name}
                onChange={(event) =>
                  update(item.id, "name", event.target.value)
                }
                placeholder="变量名，例如 APP_ENV"
                aria-label={`环境变量 ${index + 1} 名称`}
                autoComplete="off"
                spellCheck={false}
              />
              <Input
                value={item.value}
                onChange={(event) =>
                  update(item.id, "value", event.target.value)
                }
                placeholder="变量值（可为空）"
                aria-label={`环境变量 ${index + 1} 值`}
                autoComplete="off"
                spellCheck={false}
              />
              <Button
                type="button"
                variant="ghost"
                size="icon"
                className="h-8 w-8 text-red-600 hover:bg-red-50 hover:text-red-700"
                onClick={() =>
                  onChange(variables.filter((row) => row.id !== item.id))
                }
                aria-label={`删除环境变量 ${index + 1}`}
              >
                <Trash2 className="h-4 w-4" />
              </Button>
            </div>
          ))}
        </div>
      )}
    </section>
  );
}
