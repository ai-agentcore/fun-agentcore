import React from "react";
import {
  AGENT_COMPUTE_OPTIONS,
  isAgentComputeClass,
  type AgentComputeClass,
} from "../utils/agentComputeClass";

interface Props {
  value: string;
  onChange: (value: AgentComputeClass) => void;
}

export function AgentComputeClassSelect({ value, onChange }: Props) {
  return (
    <label className="block">
      <span className="mb-2 block text-sm font-medium text-gray-900">
        资源规格 <span className="text-red-500">*</span>
      </span>
      <select
        aria-label="资源规格"
        value={value}
        onChange={(event) => {
          if (isAgentComputeClass(event.target.value))
            onChange(event.target.value);
        }}
        className="h-10 w-full rounded-md border border-gray-300 bg-white px-3 text-sm"
      >
        {!isAgentComputeClass(value) && (
          <option value={value} disabled>
            {value ? "当前规格" : "请选择资源规格"}
          </option>
        )}
        {AGENT_COMPUTE_OPTIONS.map((option) => (
          <option key={option.value} value={option.value}>
            {option.label}
          </option>
        ))}
      </select>
    </label>
  );
}
