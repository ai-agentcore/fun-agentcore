import React from "react";
import {
  Archive,
  Bot,
  Database,
  HelpCircle,
  Lightbulb,
  Sparkles,
  Terminal,
  Users,
  Wrench,
  X,
} from "lucide-react";
import { useLocation, useNavigate } from "react-router-dom";
import { cn } from "../lib/utils";
import { Button } from "./ui/button";

interface SidebarProps {
  isOpen: boolean;
  onClose: () => void;
}

interface NavItem {
  path: string;
  label: string;
  icon: React.ComponentType<{ className?: string }>;
  matchPrefix?: boolean;
}

const resourceItems: NavItem[] = [
  { path: "/square", label: "广场", icon: Users },
  { path: "/history", label: "历史", icon: Archive },
];

const workspaceItems: NavItem[] = [
  {
    path: "/my-agents",
    label: "我的 Agent",
    icon: Sparkles,
    matchPrefix: true,
  },
  {
    path: "/knowledge-bases",
    label: "知识库",
    icon: Database,
    matchPrefix: true,
  },
  { path: "/memory", label: "记忆", icon: Bot, matchPrefix: true },
  { path: "/tools", label: "工具", icon: Wrench, matchPrefix: true },
  { path: "/skills", label: "Skill", icon: Lightbulb, matchPrefix: true },
];

const supportItems: NavItem[] = [
  { path: "/cli", label: "命令行工具", icon: Terminal },
  { path: "/faq", label: "常见问题", icon: HelpCircle },
];

export const Sidebar: React.FC<SidebarProps> = ({ isOpen, onClose }) => {
  const navigate = useNavigate();
  const location = useLocation();

  const renderItem = (item: NavItem) => {
    const Icon = item.icon;
    const active = item.matchPrefix
      ? location.pathname === item.path ||
        location.pathname.startsWith(`${item.path}/`)
      : location.pathname === item.path;
    return (
      <button
        key={item.path}
        type="button"
        onClick={() => {
          navigate(item.path);
          if (window.innerWidth < 768) onClose();
        }}
        className={cn(
          "w-full flex items-center space-x-2 px-3 py-2.5 rounded-lg text-sm font-medium transition-all",
          active
            ? "bg-indigo-50 text-slate-900 ring-1 ring-inset ring-indigo-100"
            : "text-slate-700 hover:bg-slate-50 hover:text-slate-900",
        )}
      >
        <Icon className="h-4 w-4" />
        <span>{item.label}</span>
      </button>
    );
  };

  return (
    <>
      {isOpen && (
        <div
          className="fixed inset-0 bg-black/50 z-40 md:hidden"
          onClick={onClose}
        />
      )}
      <aside
        className={cn(
          "fixed left-0 top-16 h-[calc(100vh-4rem)] w-52 bg-white border-r transition-transform duration-300 z-40 overflow-y-auto flex flex-col",
          isOpen ? "translate-x-0" : "-translate-x-full md:translate-x-0",
        )}
      >
        <div className="flex items-center justify-between p-4 md:hidden border-b">
          <span className="font-semibold">导航菜单</span>
          <Button variant="ghost" size="icon" onClick={onClose}>
            <X className="h-5 w-5" />
          </Button>
        </div>
        <nav className="flex-1 flex flex-col justify-between p-4">
          <div className="space-y-4">
            <div className="space-y-1">{resourceItems.map(renderItem)}</div>
            <div className="space-y-1 border-t pt-4">
              {workspaceItems.map(renderItem)}
            </div>
          </div>
          <div className="space-y-1 mt-6 pt-4 border-t">
            {supportItems.map(renderItem)}
          </div>
        </nav>
      </aside>
    </>
  );
};
