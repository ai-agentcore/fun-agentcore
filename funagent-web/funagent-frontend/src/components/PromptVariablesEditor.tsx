import React from "react";
import { Plus, Trash2 } from "lucide-react";
import { Button } from "./ui/button";
import { Input } from "./ui/input";

export type PromptVariableDraft = {
  id: string;
  name: string;
  defaultValue: string;
  description: string;
};

export const PromptVariablesEditor: React.FC<{
  variables: PromptVariableDraft[];
  onChange: (variables: PromptVariableDraft[]) => void;
}> = ({ variables, onChange }) => {
  const update = (
    id: string,
    field: "name" | "defaultValue" | "description",
    value: string,
  ) =>
    onChange(
      variables.map((item) =>
        item.id === id ? { ...item, [field]: value } : item,
      ),
    );

  return (
    <div className="mt-5 rounded-xl border border-gray-200 p-4">
      <div className="flex items-center justify-between gap-3">
        <div>
          <h3 className="text-sm font-medium text-gray-900">提示词变量</h3>
          <p className="mt-1 text-xs text-gray-500">
            在提示词中使用变量名，由调用方传值；未传时使用默认值。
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
                    : `${Date.now()}-${variables.length}`,
                name: "",
                defaultValue: "",
                description: "",
              },
            ])
          }
        >
          <Plus className="mr-1 h-4 w-4" /> 添加变量
        </Button>
      </div>
      {variables.length === 0 ? (
        <p className="mt-4 rounded-lg border border-dashed border-gray-200 px-3 py-5 text-center text-xs text-gray-500">
          暂未配置提示词变量
        </p>
      ) : (
        <div className="mt-4 space-y-3">
          {variables.map((variable, index) => (
            <div
              key={variable.id}
              className="rounded-lg border border-gray-200 bg-gray-50/50 p-3"
            >
              <div className="grid grid-cols-[minmax(0,1fr)_minmax(0,1.5fr)_minmax(0,1fr)_auto] items-center gap-3">
                <Input
                  value={variable.name}
                  onChange={(event) =>
                    update(variable.id, "name", event.target.value)
                  }
                  placeholder="变量名，例如 user_name"
                  aria-label={`变量 ${index + 1} 名称`}
                />
                <Input
                  value={variable.description}
                  onChange={(event) =>
                    update(variable.id, "description", event.target.value)
                  }
                  placeholder="变量说明（可选）"
                  aria-label={`变量 ${index + 1} 说明`}
                />
                <Input
                  value={variable.defaultValue}
                  onChange={(event) =>
                    update(variable.id, "defaultValue", event.target.value)
                  }
                  placeholder="默认值（可选）"
                  aria-label={`变量 ${index + 1} 默认值`}
                />
                <Button
                  type="button"
                  variant="ghost"
                  size="icon"
                  className="h-8 w-8"
                  onClick={() =>
                    onChange(
                      variables.filter((item) => item.id !== variable.id),
                    )
                  }
                  aria-label={`删除变量 ${index + 1}`}
                >
                  <Trash2 className="h-4 w-4 text-red-500" />
                </Button>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
};
