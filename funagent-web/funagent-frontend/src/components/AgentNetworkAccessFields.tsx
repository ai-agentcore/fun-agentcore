import React from "react";
import type { AgentCoreNetworkInput } from "../api/agentCoreAgents";

interface Props {
  value: AgentCoreNetworkInput;
  onChange: (value: AgentCoreNetworkInput) => void;
  vpcEnabled: boolean;
  vpcDisabledReason?: string;
  onRetry?: () => void;
}

export function AgentNetworkAccessFields({
  value,
  onChange,
  vpcEnabled,
  vpcDisabledReason,
  onRetry,
}: Props) {
  return (
    <fieldset>
      <legend className="mb-3 text-sm font-medium text-gray-900">
        网络访问
      </legend>
      <div className="space-y-3">
        <label className="flex cursor-pointer items-center gap-3 rounded-lg border border-gray-200 px-4 py-3 text-sm text-gray-900">
          <input
            type="checkbox"
            checked={value.accessInternet?.enabled ?? true}
            onChange={(event) =>
              onChange({
                ...value,
                accessInternet: { enabled: event.target.checked },
              })
            }
            className="h-4 w-4 rounded border-gray-300 text-indigo-600"
          />
          允许访问公网
        </label>
        <label
          className={`flex items-center gap-3 rounded-lg border border-gray-200 px-4 py-3 text-sm ${vpcEnabled ? "cursor-pointer text-gray-900" : "cursor-not-allowed bg-gray-50 text-gray-400"}`}
        >
          <input
            type="checkbox"
            checked={vpcEnabled && (value.accessVpc?.enabled ?? false)}
            disabled={!vpcEnabled}
            onChange={(event) =>
              onChange({
                ...value,
                accessVpc: { enabled: vpcEnabled && event.target.checked },
              })
            }
            className="h-4 w-4 rounded border-gray-300 text-indigo-600"
          />
          允许访问工作空间 VPC
        </label>
      </div>
      <p className="mt-2 text-xs text-gray-500">
        {vpcEnabled
          ? "VPC 使用当前工作空间的网络配置，无需单独选择。"
          : vpcDisabledReason}
        {onRetry && (
          <button
            type="button"
            className="ml-2 text-indigo-600 underline"
            onClick={onRetry}
          >
            重试
          </button>
        )}
      </p>
    </fieldset>
  );
}
