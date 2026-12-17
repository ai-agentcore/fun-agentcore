/** 从编排/对话配置返回「我的 Agent」等列表页时带给 DeveloperAppShell，用于展开左侧导航（含窄屏抽屉） */
export const RESTORE_SHELL_SIDEBAR_NAV_STATE = {
  restoreShellSidebar: true,
} as const;

/**
 * Flow 微应用（Alfa）会在 document 上挂全局样式。Hash 路由下仅改 `#/...` 往往不会触发整页重载，
 * 需临时附加 query 强制浏览器重新拉取文档；首屏再 strip 掉，避免地址栏残留。
 */
export const FLOW_SHELL_EXIT_QUERY = "_flowShellExit";

/** 从流程编排页返回「我的 Agent」并强制整页重载 */
export function exitWorkflowToMyAgents(): void {
  const url = new URL(window.location.href);
  url.hash = "#/my-agents";
  url.searchParams.set(FLOW_SHELL_EXIT_QUERY, String(Date.now()));
  window.location.replace(url.toString());
}

export function stripFlowShellExitFromUrl(): void {
  const url = new URL(window.location.href);
  if (!url.searchParams.has(FLOW_SHELL_EXIT_QUERY)) return;
  url.searchParams.delete(FLOW_SHELL_EXIT_QUERY);
  const qs = url.searchParams.toString();
  const search = qs ? `?${qs}` : "";
  window.history.replaceState(
    null,
    "",
    `${url.pathname}${search}${url.hash}`,
  );
}
