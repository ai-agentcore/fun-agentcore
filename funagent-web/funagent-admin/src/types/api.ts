/** 系统概览接口返回。 */
export interface AdminOverviewResult {
  totalUsers?: number;
  activeUsers?: number;
  totalWorkspaces?: number;
  enabledWorkspaces?: number;
  totalUserGroups?: number;
}

export interface VersionResult {
  version?: string;
  releaseDate?: string;
  releaseTime?: number;
  releaseNotes?: string[];
}

export interface AnnouncementItemResult {
  title?: string;
  message?: string;
  publishTime?: string;
}
