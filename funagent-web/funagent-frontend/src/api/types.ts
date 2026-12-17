export type { ApiResponse } from "./dto/funagent";

export interface LoginSuccessData {
  message: string;
}

export interface AuthResult {
  access_token: string;
  token_type?: string;
  expires_in?: number;
}

export interface DeveloperRegisterResult {
  userId: string;
  email: string;
}

export interface DeveloperDetailResult {
  id: string;
  userName: string;
  email: string;
  avatarUrl?: string;
  userGroupId: string;
  status?: number;
  lastLoginAt?: string;
  createdAt?: string;
}

export interface DeveloperLoginParam {
  email: string;
  password: string;
}

export interface DeveloperSsoLoginParam {
  idToken: string;
}

export interface OidcAuthorizeUrlResult {
  authorizationUrl?: string | null;
  state?: string | null;
}

export interface SendRegisterCodeParam {
  email: string;
}

export interface DeveloperRegisterParam {
  name: string;
  email: string;
  password: string;
  verificationCode: string;
  userGroupId?: string;
}

export interface UpdateDeveloperPasswordParam {
  newPassword: string;
}

/** 当前用户已获授权的工作空间。 */
export interface WorkspaceResult {
  id: string;
  name: string;
  regionId?: string;
  accessMode?: "ALL" | "SELECTED";
  available?: boolean;
}
