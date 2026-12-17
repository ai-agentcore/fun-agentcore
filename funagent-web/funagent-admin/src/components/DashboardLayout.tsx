import React, { useState } from "react";
import { Outlet, useNavigate, useLocation } from "react-router-dom";
import {
  LayoutDashboard,
  Shield,
  Settings,
  Layers,
  LogOut,
  Menu,
  X,
  Users,
  Key,
  Terminal,
  type LucideIcon,
} from "lucide-react";
import { logoutAdmin } from "../services/auth";

interface MenuItem {
  path: string;
  label: string;
  icon: LucideIcon;
  /** 查询串，不含 ?，例如 tab=groups；与 path 组合用于导航与高亮 */
  search?: string;
}

interface MenuGroup {
  label: string;
  pathPrefix: string;
  children: MenuItem[];
  /** 分组外层样式，如与上一区块的间距 */
  sectionClassName?: string;
}

function menuItemToHref(item: MenuItem): string {
  if (!item.search) return item.path;
  return `${item.path}?${item.search}`;
}

function isMenuItemActive(
  pathname: string,
  search: string,
  item: MenuItem,
): boolean {
  if (pathname !== item.path) return false;
  if (!item.search) return true;
  const expected = new URLSearchParams(item.search);
  const actual = new URLSearchParams(search);
  const tab = expected.get("tab");
  if (tab !== null) {
    const actualTab = actual.get("tab") || "groups";
    return actualTab === tab;
  }
  for (const [k, v] of expected) {
    if (actual.get(k) !== v) return false;
  }
  return true;
}

type MenuEntry = MenuItem | MenuGroup;

function isGroup(entry: MenuEntry): entry is MenuGroup {
  return "children" in entry;
}

/** 无记录时默认展开，与历史行为一致 */
const SIDEBAR_OPEN_STORAGE_KEY = "funagent-admin-sidebar-open";

function readStoredSidebarOpen(): boolean {
  if (typeof window === "undefined") return true;
  try {
    const raw = window.localStorage.getItem(SIDEBAR_OPEN_STORAGE_KEY);
    if (raw === null) return true;
    return raw === "1" || raw === "true";
  } catch {
    return true;
  }
}

function persistSidebarOpen(open: boolean): void {
  try {
    window.localStorage.setItem(SIDEBAR_OPEN_STORAGE_KEY, open ? "1" : "0");
  } catch {
    // 私密模式等场景下忽略
  }
}

const DashboardLayout: React.FC = () => {
  const navigate = useNavigate();
  const location = useLocation();
  const [sidebarOpen, setSidebarOpen] = useState(() => readStoredSidebarOpen());

  const menuEntries: MenuEntry[] = [
    { path: "/overview", label: "概览", icon: LayoutDashboard },
    {
      label: "权限管理",
      pathPrefix: "/permission",
      sectionClassName: "border-t border-gray-200/80 mt-3 pt-3",
      children: [
        {
          path: "/permission",
          label: "用户组管理",
          icon: Shield,
          search: "tab=groups",
        },
        {
          path: "/permission",
          label: "用户管理",
          icon: Users,
          search: "tab=users",
        },
        {
          path: "/permission",
          label: "工作空间管理",
          icon: Layers,
          search: "tab=workspaces",
        },
      ],
    },
    {
      label: "设置",
      pathPrefix: "/settings",
      sectionClassName: "border-t border-gray-200/80 mt-3 pt-3",
      children: [
        { path: "/settings", label: "系统设置", icon: Settings },
        { path: "/api-keys", label: "API Key", icon: Key },
      ],
    },
    {
      label: "工具",
      pathPrefix: "/cli",
      sectionClassName: "border-t border-gray-200/80 mt-3 pt-3",
      children: [{ path: "/cli", label: "命令行工具", icon: Terminal }],
    },
  ];

  const handleLogout = async () => {
    await logoutAdmin();
    navigate("/login");
  };

  return (
    <div className="flex h-screen bg-[#F5F7FA]">
      <aside
        className={`${
          sidebarOpen ? "w-64" : "w-20"
        } bg-[#F8F9FA] border-r border-gray-200/80 transition-all duration-300 flex flex-col`}
      >
        <div className="h-16 px-4 flex items-center justify-between border-b border-gray-200/80 bg-[#F8F9FA]">
          {sidebarOpen && (
            <span className="text-lg font-semibold text-gray-900">
              FunAgent 管理后台
            </span>
          )}
          <button
            onClick={() =>
              setSidebarOpen((prev) => {
                const next = !prev;
                persistSidebarOpen(next);
                return next;
              })
            }
            className="p-2 hover:bg-gray-200/60 rounded-lg transition-colors text-gray-700"
          >
            {sidebarOpen ? <X size={20} /> : <Menu size={20} />}
          </button>
        </div>

        <nav className="flex-1 p-3 overflow-y-auto flex flex-col gap-1">
          {menuEntries.map((entry) => {
            if (!isGroup(entry)) {
              const item = entry;
              const Icon = item.icon;
              const isActive = isMenuItemActive(
                location.pathname,
                location.search,
                item,
              );
              return (
                <button
                  key={menuItemToHref(item)}
                  onClick={() => navigate(menuItemToHref(item))}
                  className={`w-full flex items-center gap-2 rounded-lg text-sm font-medium transition-all ${
                    isActive
                      ? "p-2 bg-[linear-gradient(270deg,rgba(169,198,255,0.15)_0%,rgba(112,164,255,0.15)_100%)] text-[#151517] shadow-none"
                      : "px-3 py-2.5 text-gray-800 hover:bg-gray-200/50 hover:text-gray-900"
                  } ${!sidebarOpen ? "justify-center" : ""}`}
                >
                  <Icon className="h-4 w-4 shrink-0" />
                  {sidebarOpen && <span>{item.label}</span>}
                </button>
              );
            }

            const group = entry;
            return (
              <div
                key={group.pathPrefix}
                className={group.sectionClassName ?? "mt-4"}
              >
                {sidebarOpen && (
                  <div className="px-3 py-2">
                    <span className="text-xs font-semibold text-gray-500/90">
                      {group.label}
                    </span>
                  </div>
                )}

                <div className="space-y-1">
                  {group.children.map((child) => {
                    const ChildIcon = child.icon;
                    const isActive = isMenuItemActive(
                      location.pathname,
                      location.search,
                      child,
                    );
                    const href = menuItemToHref(child);
                    return (
                      <button
                        key={href}
                        type="button"
                        onClick={() => navigate(href)}
                        className={`w-full flex items-center gap-2 rounded-lg text-sm font-medium transition-all ${
                          isActive
                            ? "p-2 bg-[linear-gradient(270deg,rgba(169,198,255,0.15)_0%,rgba(112,164,255,0.15)_100%)] text-[#151517] shadow-none"
                            : "px-3 py-2.5 text-gray-800 hover:bg-gray-200/50 hover:text-gray-900"
                        } ${!sidebarOpen ? "justify-center" : ""}`}
                      >
                        <ChildIcon className="h-4 w-4 shrink-0" />
                        {sidebarOpen && <span>{child.label}</span>}
                      </button>
                    );
                  })}
                </div>
              </div>
            );
          })}
        </nav>

        <div className="p-3 border-t border-gray-200/80">
          <button
            onClick={handleLogout}
            className={`w-full flex items-center gap-2 px-3 py-2.5 rounded-lg text-sm font-medium transition-all text-gray-800 hover:bg-gray-200/50 hover:text-gray-900 ${!sidebarOpen ? "justify-center" : ""}`}
          >
            <LogOut className="h-4 w-4 shrink-0" />
            {sidebarOpen && <span>退出登录</span>}
          </button>
        </div>
      </aside>

      <main className="flex min-h-0 flex-1 flex-col overflow-hidden bg-[#F5F7FA]">
        <div className="flex min-h-0 flex-1 flex-col overflow-hidden">
          <Outlet />
        </div>
      </main>
    </div>
  );
};

export default DashboardLayout;
