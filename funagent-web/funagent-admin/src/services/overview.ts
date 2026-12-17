import { adminFetch, apiUrl, redirectIfUnauthorized } from "../config/api";
import { getServerErrorMessage } from "../utils/errorMessage";
import type {
  AdminOverviewResult,
  VersionResult,
  AnnouncementItemResult,
} from "../types/api";

export interface OverviewStats {
  users: number;
  workspaces: number;
  userGroups: number;
  activeUsers: number;
  enabledWorkspaces: number;
}

export interface VersionInfo {
  version: string;
  releaseDate: string;
  environment: string;
  updates: string[];
}

export interface AnnouncementItem {
  id: number;
  title: string;
  content: string;
  date: string;
  type: "warning" | "success" | "info";
}

export interface SupportInfo {
  dingGroupName: string;
  dingGroupId: string;
  ticketUrl: string;
  workingHours: string;
}

export interface SystemStatus {
  service: string;
  database: string;
  storage: string;
}

export interface OverviewData {
  stats: OverviewStats;
  systemInfo: VersionInfo;
  announcements: AnnouncementItem[];
  support: SupportInfo;
  systemStatus: SystemStatus;
}

export interface CredentialsGuardResult {
  accessKey: string;
}

export class OverviewServiceError extends Error {
  constructor(message: string) {
    super(message);
    this.name = "OverviewServiceError";
  }
}

const isMockMode = (): boolean =>
  typeof __MOCK_API__ !== "undefined" && __MOCK_API__;

const sleep = (ms = 450): Promise<void> =>
  new Promise((resolve) => {
    window.setTimeout(resolve, ms);
  });

const DEFAULT_DATA: OverviewData = {
  stats: {
    users: 156,
    workspaces: 12,
    userGroups: 8,
    activeUsers: 142,
    enabledWorkspaces: 11,
  },
  systemInfo: {
    version: "v2.5.3",
    releaseDate: "2026-11-10",
    environment: "生产环境",
    updates: [
      "新增用户组和工作空间授权管理功能",
      "优化权限配置流程，支持资源继承",
      "增强成员管理能力，支持角色分配",
      "修复已知问题，提升系统稳定性",
    ],
  },
  announcements: [
    // {
    //   id: 1,
    //   title: "系统维护通知",
    //   content:
    //     "系统将于本周六凌晨2:00-4:00进行例行维护，期间服务可能短暂中断。",
    //   date: "2025-02-24",
    //   type: "warning",
    // },
    // {
    //   id: 2,
    //   title: "v2.5.3 版本更新",
    //   content: "新增用户组管理功能，优化权限配置流程，修复已知问题。",
    //   date: "2025-02-20",
    //   type: "info",
    // },
    // {
    //   id: 3,
    //   title: "新功能上线",
    //   content: "用户空间成员管理功能已上线，支持更灵活的协作管理。",
    //   date: "2025-02-15",
    //   type: "success",
    // },
  ],
  support: {
    dingGroupName: "FunAgent 客户群",
    dingGroupId: "134570017218",
    ticketUrl: "https://smartservice.console.aliyun.com/service/create-ticket",
    workingHours: "工作日 9:00-18:00",
  },
  systemStatus: {
    service: "正常",
    database: "正常",
    storage: "正常",
  },
};

const request = async <T>(path: string): Promise<T> => {
  let response: Response;
  try {
    response = await adminFetch(apiUrl(path), { credentials: "include" });
  } catch (_error) {
    throw new OverviewServiceError("网络异常，请稍后重试");
  }

  let body: unknown = null;
  try {
    body = await response.json();
  } catch (_error) {
    body = null;
  }

  redirectIfUnauthorized(body);

  if (!response.ok) {
    throw new OverviewServiceError(
      getServerErrorMessage(body, "概览数据请求失败，请重试"),
    );
  }
  return body as T;
};

const asObject = (raw: unknown): Record<string, unknown> =>
  raw && typeof raw === "object" ? (raw as Record<string, unknown>) : {};

const pick = (raw: unknown): Record<string, unknown> => {
  const source = asObject(raw);
  const data = asObject(source.data);
  return Object.keys(data).length > 0 ? data : source;
};

const asNumber = (value: unknown, fallback: number): number =>
  typeof value === "number" && Number.isFinite(value) ? value : fallback;

const asString = (value: unknown, fallback: string): string =>
  typeof value === "string" && value.trim() ? value : fallback;

const parseCredentialsGuard = (raw: unknown): CredentialsGuardResult => {
  const source = pick(raw);
  return {
    accessKey: asString(source.accessKey, ""),
  };
};

const parseOverview = (
  raw: unknown,
): Pick<OverviewData, "stats" | "systemStatus" | "support"> => {
  const source = pick(raw);
  const statsSource = asObject(source.stats);
  const statusSource = asObject(source.systemStatus);
  const supportSource = asObject(source.support);
  return {
    stats: {
      users: asNumber(
        source.totalUsers ??
          statsSource.totalUsers ??
          source.users ??
          statsSource.users,
        DEFAULT_DATA.stats.users,
      ),
      workspaces: asNumber(
        source.totalWorkspaces ??
          statsSource.totalWorkspaces ??
          source.workspaces ??
          statsSource.workspaces,
        DEFAULT_DATA.stats.workspaces,
      ),
      userGroups: asNumber(
        source.totalUserGroups ??
          statsSource.totalUserGroups ??
          source.userGroups ??
          statsSource.userGroups,
        DEFAULT_DATA.stats.userGroups,
      ),
      activeUsers: asNumber(
        source.activeUsers ??
          statsSource.activeUsers ??
          source.activeUsers ??
          statsSource.activeUsers,
        DEFAULT_DATA.stats.activeUsers,
      ),
      enabledWorkspaces: asNumber(
        source.enabledWorkspaces ?? statsSource.enabledWorkspaces,
        DEFAULT_DATA.stats.enabledWorkspaces,
      ),
    },
    systemStatus: {
      service: asString(
        source.serviceStatus ?? statusSource.service,
        DEFAULT_DATA.systemStatus.service,
      ),
      database: asString(
        source.databaseStatus ?? statusSource.database,
        DEFAULT_DATA.systemStatus.database,
      ),
      storage: asString(
        source.storageStatus ?? statusSource.storage,
        DEFAULT_DATA.systemStatus.storage,
      ),
    },
    support: {
      dingGroupName: asString(
        source.supportDingGroupName ?? supportSource.dingGroupName,
        DEFAULT_DATA.support.dingGroupName,
      ),
      dingGroupId: asString(
        source.supportDingGroupId ?? supportSource.dingGroupId,
        DEFAULT_DATA.support.dingGroupId,
      ),
      ticketUrl: asString(
        source.supportTicketUrl ?? supportSource.ticketUrl,
        DEFAULT_DATA.support.ticketUrl,
      ),
      workingHours: asString(
        source.supportWorkingHours ?? supportSource.workingHours,
        DEFAULT_DATA.support.workingHours,
      ),
    },
  };
};

/** 将 releaseTime 毫秒时间戳格式化为 yyyy-MM-dd */
const formatReleaseTime = (ms: unknown): string => {
  if (typeof ms !== "number" || !Number.isFinite(ms)) return "";
  try {
    const d = new Date(ms);
    const y = d.getFullYear();
    const m = String(d.getMonth() + 1).padStart(2, "0");
    const day = String(d.getDate()).padStart(2, "0");
    return `${y}-${m}-${day}`;
  } catch {
    return "";
  }
};

/** 解析 /api/system/version 单条版本对象为概览用 VersionInfo（version、releaseDate、releaseTime、releaseNotes 来自接口） */
const parseVersion = (raw: unknown): VersionInfo => {
  const source = pick(raw);
  const releaseNotes = Array.isArray(source.releaseNotes)
    ? (source.releaseNotes as unknown[]).filter(
        (item): item is string => typeof item === "string",
      )
    : [];
  const updates =
    releaseNotes.length > 0
      ? releaseNotes
      : (() => {
          const notes = asString(source.releaseDate, "");
          return notes
            ? notes.split(/\n/).filter((s) => s.trim())
            : Array.isArray(source.updates)
              ? (source.updates as unknown[]).filter(
                  (item): item is string => typeof item === "string",
                )
              : DEFAULT_DATA.systemInfo.updates;
        })();
  const releaseDate =
    asString(source.releaseDate, "") || formatReleaseTime(source.releaseTime);
  return {
    version: asString(source.version, DEFAULT_DATA.systemInfo.version),
    releaseDate: releaseDate || DEFAULT_DATA.systemInfo.releaseDate,
    environment: asString(source.environment, "生产环境"),
    updates: updates.length > 0 ? updates : DEFAULT_DATA.systemInfo.updates,
  };
};

const parseAnnouncements = (raw: unknown): AnnouncementItem[] => {
  const source = pick(raw);
  const rawObj =
    raw && typeof raw === "object" ? (raw as Record<string, unknown>) : {};
  const list = Array.isArray(rawObj.data)
    ? rawObj.data
    : Array.isArray(source.announcements)
      ? source.announcements
      : Array.isArray(source.content)
        ? source.content
        : Array.isArray(raw)
          ? raw
          : [];

  return list
    .map((item, index) => {
      const row = asObject(item) as Partial<AnnouncementItemResult>;
      return {
        id: index + 1,
        title: asString(row.title, "系统公告"),
        content: asString(
          row.message ?? (row as Record<string, unknown>).content,
          "",
        ),
        date: asString(
          row.publishTime ?? (row as Record<string, unknown>).date,
          "",
        ),
        type: "info" as const,
      };
    })
    .filter((item) => item.content || item.title);
};

/** 从 /api/system/version 的响应中取出「当前版本」对象（列表首项）。支持裸数组或 { data: [] } 包装。 */
function getFirstVersionPayload(raw: unknown): unknown {
  if (Array.isArray(raw) && raw.length > 0) {
    return raw[0];
  }
  const obj =
    raw && typeof raw === "object" ? (raw as Record<string, unknown>) : {};
  const list = obj.data;
  if (Array.isArray(list) && list.length > 0) {
    return list[0];
  }
  return raw;
}

export const fetchOverviewData = async (): Promise<OverviewData> => {
  if (isMockMode()) {
    await sleep();
    return DEFAULT_DATA;
  }

  const [overviewRaw, versionRaw] = await Promise.all([
    request<unknown>("/system/overview"),
    request<unknown>("/system/version"),
  ]);

  const parsedOverview = parseOverview(overviewRaw);
  const versionPayload = getFirstVersionPayload(versionRaw);
  return {
    stats: parsedOverview.stats,
    support: parsedOverview.support,
    systemStatus: parsedOverview.systemStatus,
    systemInfo: parseVersion(versionPayload),
    announcements: [],
  };
};

export const hasAliyunAccessKeyConfigured = async (): Promise<boolean> => {
  if (isMockMode()) {
    await sleep();
    return true;
  }

  const credentialsRaw = await request<unknown>("/system/settings/credentials");
  const credentials = parseCredentialsGuard(credentialsRaw);
  return credentials.accessKey.trim().length > 0;
};
