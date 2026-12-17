import React, { useEffect, useState } from "react";
import { useNavigate, useSearchParams } from "react-router-dom";
import UserGroupPanel from "../components/permission/UserGroupPanel";
import UserManagementPanel from "../components/permission/UserManagementPanel";
import WorkspacePanel from "../components/permission/WorkspacePanel";
import { hasAliyunAccessKeyConfigured } from "../services/overview";

const validTabIds = ["groups", "users", "workspaces"] as const;
type PermissionTabId = (typeof validTabIds)[number];

const TAB_LABELS: Record<PermissionTabId, string> = {
  groups: "用户组管理",
  users: "用户管理",
  workspaces: "工作空间管理",
};

const PermissionPage: React.FC = () => {
  const navigate = useNavigate();
  const [credentialsChecked, setCredentialsChecked] = useState(false);

  const normalizeTab = (tab: string | null): PermissionTabId =>
    tab && validTabIds.includes(tab as PermissionTabId)
      ? (tab as PermissionTabId)
      : "groups";

  const [searchParams, setSearchParams] = useSearchParams();
  const tabFromUrl = searchParams.get("tab");
  const [activeTab, setActiveTab] = useState(() => normalizeTab(tabFromUrl));

  useEffect(() => {
    let cancelled = false;
    void (async () => {
      const hasAccessKey = await hasAliyunAccessKeyConfigured();
      if (cancelled) return;
      if (!hasAccessKey) {
        window.sessionStorage.setItem(
          "overview_redirect_reason",
          "aliyun_aksk_required",
        );
        navigate("/settings", { replace: true });
        return;
      }
      setCredentialsChecked(true);
    })();
    return () => {
      cancelled = true;
    };
  }, [navigate]);

  useEffect(() => {
    const nextActiveTab = normalizeTab(tabFromUrl);
    if (activeTab !== nextActiveTab) {
      setActiveTab(nextActiveTab);
    }
    if (tabFromUrl !== nextActiveTab) {
      setSearchParams({ tab: nextActiveTab }, { replace: true });
    }
  }, [activeTab, tabFromUrl, setSearchParams]);

  if (!credentialsChecked) {
    return (
      <div className="flex min-h-0 flex-1 items-center justify-center py-12 text-center text-sm text-gray-500">
        权限管理加载中...
      </div>
    );
  }

  const sectionTitle =
    TAB_LABELS[activeTab as PermissionTabId] ?? TAB_LABELS.groups;

  return (
    <div className="min-h-0 flex-1 overflow-y-auto bg-[#F5F7FA] p-8">
      <div className="mb-8">
        <h1 className="mb-1 text-2xl font-semibold text-[#333333]">
          {sectionTitle}
        </h1>
        <p className="text-sm text-[#666666]">
          管理用户、用户组及其工作空间与资源授权
        </p>
      </div>

      <div
        className={
          activeTab === "groups"
            ? "overflow-hidden rounded-[10px] border border-gray-200/80 bg-white shadow-[0_1px_2px_rgba(0,0,0,0.04)]"
            : "rounded-[10px] border border-gray-200/80 bg-white p-6 shadow-[0_1px_2px_rgba(0,0,0,0.04)]"
        }
      >
        {activeTab === "groups" && <UserGroupPanel />}
        {activeTab === "users" && <UserManagementPanel />}
        {activeTab === "workspaces" && <WorkspacePanel />}
      </div>
    </div>
  );
};

export default PermissionPage;
