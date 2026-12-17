import React, { useEffect, useState } from "react";
import { Check, Copy, Download, Terminal } from "lucide-react";

const commands: Array<[string, string]> = [
  [
    "fun workspace list / use <workspaceId>",
    "查看授权工作空间并设置默认工作空间",
  ],
  ["fun agent list", "汇总列出三类 Agent"],
  ["fun agent managed|custom|external ...", "分别管理三类 Agent"],
  ["fun memory list / get / create / update / delete", "管理记忆"],
  ["fun mcp list / get / create / update / delete / tools", "管理 MCP Server"],
  ["fun skill list / get / version", "查询 Skill"],
  ["fun model-connection ...", "管理模型连接"],
  ["fun model ...", "管理模型"],
  ["fun credential ...", "管理凭证"],
  ["fun endpoint list / get / api-key", "查询 Service Endpoint"],
  ["fun api <METHOD> <path>", "调用未提供友好命令的 FunAgent API"],
];

const CodeBlock: React.FC<{ code: string }> = ({ code }) => {
  const [copied, setCopied] = useState(false);
  return (
    <div className="relative rounded-lg bg-slate-950 p-4 text-sm text-slate-100">
      <pre className="overflow-x-auto">
        <code>{code}</code>
      </pre>
      <button
        type="button"
        className="absolute right-2 top-2 rounded p-2 text-slate-400 hover:bg-white/10 hover:text-white"
        onClick={() =>
          void navigator.clipboard.writeText(code).then(() => {
            setCopied(true);
            window.setTimeout(() => setCopied(false), 1500);
          })
        }
        aria-label="复制"
      >
        {copied ? <Check className="h-4 w-4" /> : <Copy className="h-4 w-4" />}
      </button>
    </div>
  );
};

const Cli: React.FC = () => {
  const [version, setVersion] = useState<string>();
  const origin =
    typeof window === "undefined" ? "https://<server>" : window.location.origin;
  useEffect(() => {
    fetch("/cli/version")
      .then((response) => (response.ok ? response.json() : undefined))
      .then((result) => result?.version && setVersion(result.version))
      .catch(() => undefined);
  }, []);

  return (
    <div className="mx-auto max-w-5xl space-y-6 p-8">
      <header className="flex items-start gap-3">
        <Terminal className="mt-1 h-6 w-6" />
        <div>
          <h1 className="text-2xl font-semibold text-gray-950">命令行工具</h1>
          <p className="mt-1 text-sm text-gray-500">
            FunAgent CLI 通过统一 HTTP API 管理工作空间内资源
            {version ? `，当前版本 ${version}` : ""}。
          </p>
        </div>
      </header>

      <section className="rounded-xl border border-gray-200 bg-white p-6">
        <h2 className="mb-3 flex items-center gap-2 font-semibold">
          <Download className="h-5 w-5" />
          安装与登录
        </h2>
        <CodeBlock
          code={`curl -sSL ${origin}/cli/install.sh | sh\nfun login --endpoint ${origin}\nfun workspace list\nfun workspace use <workspaceId>`}
        />
        <p className="mt-3 text-xs text-gray-500">
          凭证与默认工作空间保存在 ~/.config/fun/config.yaml，文件权限为 0600。
        </p>
      </section>

      <section className="rounded-xl border border-gray-200 bg-white p-6">
        <h2 className="mb-4 font-semibold">常用命令</h2>
        <div className="overflow-x-auto">
          <table className="w-full text-left text-sm">
            <thead>
              <tr className="border-b border-gray-200 text-gray-500">
                <th className="py-2 pr-4">命令</th>
                <th className="py-2">说明</th>
              </tr>
            </thead>
            <tbody>
              {commands.map(([command, description]) => (
                <tr key={command} className="border-b border-gray-100">
                  <td className="py-3 pr-4">
                    <code className="rounded bg-gray-100 px-2 py-1 text-xs">
                      {command}
                    </code>
                  </td>
                  <td className="py-3 text-gray-600">{description}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </section>

      <section className="rounded-xl border border-gray-200 bg-white p-6">
        <h2 className="mb-3 font-semibold">示例</h2>
        <CodeBlock
          code={`fun agent list -o json\nfun agent managed create --file managed-agent.json\nfun mcp tools <mcpServerId>\nfun memory search <memoryStoreName> --data '{"query":"订单"}'\nfun api GET /developer/workspaces/<workspaceId>/models`}
        />
        <p className="mt-3 text-xs text-gray-500">
          使用 -w/--workspace 临时指定工作空间，使用 -o json 查看完整响应。
        </p>
      </section>
    </div>
  );
};

export default Cli;
