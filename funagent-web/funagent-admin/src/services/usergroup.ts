import type { UserGroupFormPayload, UserGroupItem } from "./permission";
import { request, unwrapData } from "./permission";

interface UserGroupApiItem {
  id?: string;
  name?: string;
  description?: string;
  isDefault?: boolean;
  userCount?: number;
  createdAt?: string;
  createAt?: string;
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

const mapUserGroup = (row: UserGroupApiItem): UserGroupItem => ({
  id: row.id ?? "",
  name: row.name ?? "",
  description: row.description ?? "",
  isDefault: Boolean(row.isDefault),
  userCount: Number(row.userCount) || 0,
  createdAt: row.createdAt ?? row.createAt ?? "",
});

export interface ListUserGroupsPaginatedParam {
  pageNumber: number;
  pageSize: number;
  name?: string;
}

export interface ListUserGroupsPaginatedResult {
  items: UserGroupItem[];
  total: number;
  pageNumber: number;
  pageSize: number;
}

export async function listUserGroupsPaginated(
  param: ListUserGroupsPaginatedParam,
): Promise<ListUserGroupsPaginatedResult> {
  const query = new URLSearchParams({
    page: String(Math.max(0, param.pageNumber - 1)),
    size: String(param.pageSize),
  });
  if (param.name?.trim()) query.set("name", param.name.trim());
  const page = unwrapData<PagePayload<UserGroupApiItem>>(
    await request<unknown>(`/user-groups?${query.toString()}`),
  );
  const rows = page.content ?? page.items ?? [];
  return {
    items: rows.map(mapUserGroup),
    total: page.totalElements ?? page.total ?? rows.length,
    pageNumber: (page.number ?? Math.max(0, param.pageNumber - 1)) + 1,
    pageSize: page.size ?? page.pageSize ?? param.pageSize,
  };
}

export async function listUserGroups(
  _options?: { withResourcePermissions?: boolean },
): Promise<UserGroupItem[]> {
  return (await listUserGroupsPaginated({ pageNumber: 1, pageSize: 1000 })).items;
}

export async function createUserGroup(
  payload: UserGroupFormPayload,
): Promise<UserGroupItem> {
  return mapUserGroup(
    unwrapData<UserGroupApiItem>(
      await request<unknown>("/user-groups", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(payload),
      }),
    ),
  );
}

export async function updateUserGroup(
  id: string,
  payload: Partial<UserGroupFormPayload>,
): Promise<UserGroupItem> {
  return mapUserGroup(
    unwrapData<UserGroupApiItem>(
      await request<unknown>(`/user-groups/${encodeURIComponent(id)}/basic`, {
        method: "PUT",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(payload),
      }),
    ),
  );
}

export async function setUserGroupAsDefault(id: string): Promise<void> {
  await updateUserGroup(id, { isDefault: true });
}

export async function deleteUserGroup(id: string): Promise<void> {
  await request(`/user-groups/${encodeURIComponent(id)}`, { method: "DELETE" });
}
