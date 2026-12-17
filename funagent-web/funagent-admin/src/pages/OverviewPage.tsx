import React, { useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import {
  Users,
  Layers,
  Shield,
  ExternalLink,
  Laptop,
  Headphones,
  Server,
} from "lucide-react";
import { Button } from "../components/ui/button";
import {
  fetchOverviewData,
  hasAliyunAccessKeyConfigured,
  OverviewData,
} from "../services/overview";

const cardBase =
  "rounded-[10px] border border-gray-200/80 bg-white shadow-[0_1px_2px_rgba(0,0,0,0.04)]";

const OverviewPage: React.FC = () => {
  const navigate = useNavigate();
  const [data, setData] = useState<OverviewData | null>(null);
  const [isLoading, setIsLoading] = useState(true);
  const [loadError, setLoadError] = useState<string | null>(null);

  const loadOverview = async () => {
    try {
      setIsLoading(true);
      setLoadError(null);

      const hasAccessKey = await hasAliyunAccessKeyConfigured();
      if (!hasAccessKey) {
        window.sessionStorage.setItem(
          "overview_redirect_reason",
          "aliyun_aksk_required",
        );
        navigate("/settings", { replace: true });
        return;
      }

      const overviewData = await fetchOverviewData();
      setData(overviewData);
    } catch (error) {
      const message =
        error instanceof Error ? error.message : "概览加载失败，请重试";
      setLoadError(message);
    } finally {
      setIsLoading(false);
    }
  };

  useEffect(() => {
    void loadOverview();
  }, []);

  const statusLabelClass = (label: string) => {
    const t = label.trim();
    if (t === "异常" || t.includes("异常")) return "text-[#F5222D]";
    if (t === "正常" || t.includes("正常")) return "text-[#52C41A]";
    return "text-gray-700";
  };

  if (isLoading) {
    return (
      <div className="flex min-h-0 flex-1 items-center justify-center bg-[#F5F7FA] py-12 text-center text-sm text-gray-500">
        概览数据加载中...
      </div>
    );
  }

  if (loadError) {
    return (
      <div className="flex min-h-0 flex-1 flex-col items-center justify-center space-y-3 bg-[#F5F7FA] py-12 text-center">
        <p className="text-sm text-red-600">{loadError}</p>
        <Button variant="outline" onClick={() => void loadOverview()}>
          重试
        </Button>
      </div>
    );
  }

  if (!data) {
    return (
      <div className="flex min-h-0 flex-1 flex-col items-center justify-center space-y-3 bg-[#F5F7FA] py-12 text-center">
        <p className="text-sm text-gray-500">暂无概览数据</p>
        <Button variant="outline" onClick={() => void loadOverview()}>
          重试
        </Button>
      </div>
    );
  }

  return (
    <div className="min-h-0 flex-1 overflow-y-auto bg-[#F5F7FA] p-8">
      <div className="mb-8">
        <h1 className="text-2xl font-semibold tracking-tight text-[#333333]">
          概览
        </h1>
      </div>

      <div className="mb-6 grid grid-cols-1 gap-5 md:grid-cols-3">
        <div className={`${cardBase} flex min-h-[148px] flex-col p-6`}>
          <div className="mb-4 flex items-center gap-2">
            <Users
              className="h-5 w-5 shrink-0 text-[#333333]"
              strokeWidth={1.75}
            />
            <span className="text-sm text-[#666666]">用户数量</span>
          </div>
          <p className="text-3xl font-semibold tracking-tight text-[#333333]">
            {data.stats.users}
          </p>
          <div className="mt-auto flex justify-end pt-4">
            <span className="text-xs text-[#1890FF]">
              活跃用户 {data.stats.activeUsers}
            </span>
          </div>
        </div>

        <div className={`${cardBase} flex min-h-[148px] flex-col p-6`}>
          <div className="mb-4 flex items-center gap-2">
            <Layers
              className="h-5 w-5 shrink-0 text-[#333333]"
              strokeWidth={1.75}
            />
            <span className="text-sm text-[#666666]">工作空间</span>
          </div>
          <p className="text-3xl font-semibold tracking-tight text-[#333333]">
            {data.stats.workspaces}
          </p>
          <div className="mt-auto flex justify-end pt-4">
            <span className="text-xs text-[#52C41A]">
              已启用 {data.stats.enabledWorkspaces}
            </span>
          </div>
        </div>

        <div className={`${cardBase} flex min-h-[148px] flex-col p-6`}>
          <div className="mb-4 flex items-center gap-2">
            <Shield
              className="h-5 w-5 shrink-0 text-[#333333]"
              strokeWidth={1.75}
            />
            <span className="text-sm text-[#666666]">用户组</span>
          </div>
          <p className="text-3xl font-semibold tracking-tight text-[#333333]">
            {data.stats.userGroups}
          </p>
          <div className="mt-auto flex justify-end pt-4">
            <span className="text-xs text-[#999999]">权限配置完整</span>
          </div>
        </div>
      </div>

      <div className="grid grid-cols-1 gap-6 lg:grid-cols-3">
        <div className="space-y-6 lg:col-span-2">
          <section className={`${cardBase} p-6`}>
            <div className="mb-5 flex items-center gap-2">
              <Laptop className="h-5 w-5 text-[#333333]" strokeWidth={1.75} />
              <h2 className="text-base font-semibold text-[#333333]">
                版本信息
              </h2>
            </div>
            <div className="grid grid-cols-1 gap-6 sm:grid-cols-3">
              <div>
                <p className="mb-1 text-xs text-[#999999]">当前版本</p>
                <p className="text-lg font-semibold text-[#333333]">
                  {data.systemInfo.version}
                </p>
              </div>
              <div>
                <p className="mb-1 text-xs text-[#999999]">发布日期</p>
                <p className="text-lg font-semibold text-[#333333]">
                  {data.systemInfo.releaseDate}
                </p>
              </div>
              <div>
                <p className="mb-1 text-xs text-[#999999]">运行环境</p>
                <p className="text-lg font-semibold text-[#333333]">
                  {data.systemInfo.environment}
                </p>
              </div>
            </div>
            <div className="mt-6 border-t border-gray-100 pt-5">
              <p className="mb-3 text-sm font-medium text-[#333333]">
                更新内容
              </p>
              <ul className="list-disc space-y-1.5 pl-5 text-sm leading-relaxed text-[#666666]">
                {data.systemInfo.updates.map((item) => (
                  <li key={item}>{item}</li>
                ))}
              </ul>
            </div>
          </section>
        </div>

        <div className="space-y-6">
          <section className={`${cardBase} p-6`}>
            <div className="mb-5 flex items-center gap-2">
              <Server className="h-5 w-5 text-[#333333]" strokeWidth={1.75} />
              <h2 className="text-base font-semibold text-[#333333]">
                系统状态
              </h2>
            </div>
            <ul className="divide-y divide-gray-100">
              <li className="flex items-center justify-between py-3 first:pt-0">
                <span className="text-sm text-[#333333]">系统服务</span>
                <span
                  className={`text-sm font-medium ${statusLabelClass(data.systemStatus.service)}`}
                >
                  {data.systemStatus.service}
                </span>
              </li>
              <li className="flex items-center justify-between py-3">
                <span className="text-sm text-[#333333]">数据库</span>
                <span
                  className={`text-sm font-medium ${statusLabelClass(data.systemStatus.database)}`}
                >
                  {data.systemStatus.database}
                </span>
              </li>
              <li className="flex items-center justify-between py-3 last:pb-0">
                <span className="text-sm text-[#333333]">存储服务</span>
                <span
                  className={`text-sm font-medium ${statusLabelClass(data.systemStatus.storage)}`}
                >
                  {data.systemStatus.storage}
                </span>
              </li>
            </ul>
          </section>

          <section className={`${cardBase} p-6`}>
            <div className="mb-5 flex items-center gap-2">
              <Headphones
                className="h-5 w-5 text-[#333333]"
                strokeWidth={1.75}
              />
              <h2 className="text-base font-semibold text-[#333333]">
                技术支持
              </h2>
            </div>
            <div className="space-y-5">
              <div>
                <div className="mb-1 flex items-center gap-2">
                  <ExternalLink className="h-3.5 w-3.5 text-[#666666]" />
                  <p className="text-xs font-medium text-[#666666]">工单支持</p>
                </div>
                <a
                  href={data.support.ticketUrl}
                  target="_blank"
                  rel="noopener noreferrer"
                  className="text-sm font-medium text-[#1890FF] hover:text-[#096dd9]"
                >
                  提交工单
                </a>
                <p className="mt-1 text-xs text-[#999999]">
                  {data.support.workingHours}
                </p>
              </div>

              <div className="rounded-lg bg-[#FAFAFA] px-4 py-3">
                <p className="mb-2 text-xs font-medium text-[#333333]">
                  快速帮助
                </p>
                <ul className="space-y-1.5 text-xs leading-relaxed text-[#666666]">
                  <li className="flex gap-2">
                    <span className="text-[#999999]">•</span>
                    <span>遇到问题请先查看系统文档</span>
                  </li>
                  <li className="flex gap-2">
                    <span className="text-[#999999]">•</span>
                    <span>紧急问题可提交工单获取支持</span>
                  </li>
                  <li className="flex gap-2">
                    <span className="text-[#999999]">•</span>
                    <span>功能建议可通过工单反馈</span>
                  </li>
                </ul>
              </div>
            </div>
          </section>
        </div>
      </div>
    </div>
  );
};

export default OverviewPage;
