import type { UserFormPayload, UserItem } from "./permission";
import { PermissionServiceError, request, unwrapData } from "./permission";

interface UserApiItem {
  id?: string;
  username?: string;
  email?: string;
  userGroupId?: string;
  userGroupName?: string;
  status?: string | number;
  createAt?: string;
  createdAt?: string;
  lastLoginAt?: string;
}

interface PagePayload<T> {
  content?: T[];
  items?: T[];
  number?: number;
  pageNumber?: number;
  size?: number;
  pageSize?: number;
  totalElements?: number;
  total?: number;
}

const mapUser = (row: UserApiItem): UserItem => ({
  id: row.id ?? "",
  name: row.username ?? "",
  email: row.email ?? "",
  status:
    row.status === "ENABLED" || row.status === "active" || row.status === 1
      ? "active"
      : "disabled",
  group: row.userGroupName ?? "",
  userGroupId: row.userGroupId,
  lastLogin: row.lastLoginAt ?? "",
  createdAt: row.createAt ?? row.createdAt ?? "",
});

export interface ListUsersPaginatedParam {
  pageNumber: number;
  pageSize: number;
  search?: string;
}

export interface ListUsersPaginatedResult {
  items: UserItem[];
  total: number;
  pageNumber: number;
  pageSize: number;
}

export async function listUsersPaginated(
  param: ListUsersPaginatedParam,
): Promise<ListUsersPaginatedResult> {
  const query = new URLSearchParams({
    pageNumber: String(param.pageNumber),
    pageSize: String(param.pageSize),
  });
  const keyword = param.search?.trim();
  if (keyword) query.set(keyword.includes("@") ? "email" : "username", keyword);
  const page = unwrapData<PagePayload<UserApiItem>>(
    await request<unknown>(`/manage/users?${query.toString()}`),
  );
  const rows = page.content ?? page.items ?? [];
  return {
    items: rows.map(mapUser),
    total: page.totalElements ?? page.total ?? rows.length,
    pageNumber: page.number ?? page.pageNumber ?? param.pageNumber,
    pageSize: page.size ?? page.pageSize ?? param.pageSize,
  };
}

export async function getUserDetail(id: string): Promise<UserItem> {
  return mapUser(
    unwrapData<UserApiItem>(
      await request<unknown>(`/manage/users/${encodeURIComponent(id)}`),
    ),
  );
}

export async function createUser(payload: UserFormPayload): Promise<string> {
  const user = unwrapData<UserApiItem>(
    await request<unknown>("/manage/users", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
        username: payload.name,
        email: payload.email,
        userGroupId: payload.group,
        initialPassword: payload.initialPassword,
      }),
    }),
  );
  return user.id ?? "";
}

export async function updateUser(
  id: string,
  payload: Pick<UserFormPayload, "name" | "group"> & { email?: string },
): Promise<UserItem> {
  const user = unwrapData<UserApiItem>(
    await request<unknown>(`/manage/users/${encodeURIComponent(id)}/basic`, {
      method: "PATCH",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ username: payload.name, userGroupId: payload.group }),
    }),
  );
  return mapUser(user);
}

export async function toggleUserStatus(
  id: string,
  currentStatus: UserItem["status"],
): Promise<void> {
  const action = currentStatus === "active" ? "disable" : "enable";
  await request(`/manage/users/${encodeURIComponent(id)}/${action}`, {
    method: "POST",
  });
}

export async function deleteUser(id: string): Promise<void> {
  await request(`/manage/users/${encodeURIComponent(id)}`, { method: "DELETE" });
}

export interface BackgroundTaskItemResult {
  taskId: string;
  type: string;
  status: string;
  phase?: string;
  progress?: number;
  message?: string;
  updatedAt?: string;
  createdAt?: string;
  totalRows?: number;
  successCount?: number;
  failedUsers?: Array<{ username?: string; email?: string; reason?: string }>;
}

export const CSV_USER_IMPORT_TASK_TYPE = "CSV_USER_IMPORT";

export const isTerminalBackgroundTaskStatus = (status: string): boolean =>
  ["SUCCEEDED", "FAILED", "CANCELLED"].includes(status);

export function pickLatestNonTerminalCsvImportTask(
  tasks: BackgroundTaskItemResult[],
): BackgroundTaskItemResult | undefined {
  return tasks.find((task) => !isTerminalBackgroundTaskStatus(task.status));
}

export async function listCsvUserImportBackgroundTasks(): Promise<
  BackgroundTaskItemResult[]
> {
  const query = new URLSearchParams({
    pageNumber: "1",
    pageSize: "20",
    type: CSV_USER_IMPORT_TASK_TYPE,
  });
  const page = unwrapData<PagePayload<BackgroundTaskItemResult>>(
    await request<unknown>(`/manage/tasks?${query.toString()}`),
  );
  return page.content ?? page.items ?? [];
}

export async function enqueueCsvUserImportAsync(file: File): Promise<string> {
  const form = new FormData();
  form.append("file", file);
  const result = unwrapData<{ taskId?: string }>(
    await request<unknown>("/manage/users/import-csv", {
      method: "POST",
      body: form,
    }),
  );
  if (!result.taskId) throw new PermissionServiceError("提交导入任务失败");
  return result.taskId;
}

export async function getBackgroundTask(
  taskId: string,
): Promise<BackgroundTaskItemResult> {
  return unwrapData<BackgroundTaskItemResult>(
    await request<unknown>(`/manage/tasks/${encodeURIComponent(taskId)}`),
  );
}

export async function waitForBackgroundTaskTerminal(
  taskId: string,
  intervalMs: number,
  timeoutMs: number,
  onProgress?: (task: BackgroundTaskItemResult) => void,
): Promise<BackgroundTaskItemResult> {
  const deadline = Date.now() + timeoutMs;
  while (Date.now() < deadline) {
    const task = await getBackgroundTask(taskId);
    onProgress?.(task);
    if (isTerminalBackgroundTaskStatus(task.status)) return task;
    await new Promise((resolve) => window.setTimeout(resolve, intervalMs));
  }
  throw new PermissionServiceError("导入任务等待超时，请稍后在用户列表查看结果");
}
