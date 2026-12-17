# Fun-AgentCore API 清单

本文列出当前后端服务声明的 HTTP 接口，包括完整路径、鉴权、请求参数、请求/返回 DTO 和分页约定。记忆、知识库及来源管理章节同时提供详细 DTO 字段、状态和调用流程。清单依据 Controller、DTO、鉴权配置及 Service 实现整理，仅包含当前已提供的接口。

详细说明：[记忆](#memory-api-details) · [知识库与文件上传](#knowledge-base-api-details) · [飞书和 OSS 来源](#knowledge-base-source-api-details)。

## 1. 范围和通用约定

| 分类 | 接口数 | 内容 |
|---|---:|---|
| 用户登录与账号 | 17 | 邮箱登录、注册、SSO/第三方登录、账号和改密 |
| 管理 API | 92 | 管理员、API Key、用户、用户组、授权、配额、设置、任务和资源目录，包括 10 项云资源只读查询 |
| 用户工作空间及资源 API | 123 | 工作空间授权视图和详情、三类 Agent、模型连接/模型、凭据、工具、知识库连接、原生知识库及内容和来源管理、Skill、记忆、端点、辅助配置及对话历史 |
| **业务 REST API 合计** | **232** | 按“HTTP 方法 + 完整路径”计数，不合并相近接口 |

健康检查、CLI 分发、企业微信域名校验、页面入口和 Springdoc 地址另列，不计入以上业务 API 统计。

### 1.1 路径和鉴权

- 表中的路径均为完整路径。业务 Controller 由 `WebMvcConfig` 添加 `/api` 前缀；当前没有 `/v1` 前缀。浏览器页面的 `/user/#/...`、`/admin/#/...` 不是 API 路径。
- 免登录入口在登录表中逐项标注。其余用户 API 要求 `DEVELOPER` 身份；管理 API 要求 `ADMIN` 身份。
- JWT 可通过 `Authorization: Bearer <token>` 或 Cookie 发送。管理员 Cookie 为 `auth_token_admin`，用户 Cookie 为 `auth_token_developer`；服务端也接受 `auth_token`。
- 管理员 API Key 使用 `Authorization: Bearer fak_...`，代表管理员身份；它不是用户凭证，也不是 Agent 调用端点的 API Key。
- 用户资源操作以路径中的 `workspaceId` 为工作空间边界。账号、登录、工作空间列表等本地入口不要求先指定一个工作空间。
- 所有资源请求/响应类型均为 Fun-AgentCore 自有 DTO，代码中的 `AgentCore` 命名不表示向调用方返回 SDK 模型实例。

### 1.2 请求和响应

`Body` 表示 JSON 请求体；`Query` 表示 URL 查询参数或查询 DTO 的字段；`Multipart` 表示文件上传。路径中 `{...}` 对应必填路径参数，表中不重复列出。各 DTO 字段可通过第 6 节的源码索引查看。

“可选”表示无额外条件时允许省略；Controller 使用 `required=false` 并不代表业务一定允许缺省。OAuth 回调、ACR 选择等还受 Service 校验约束，表中按实际业务标注必填或条件必填。DTO 的字段必填性、格式和业务校验以对应类型及 Service 为准。

除流式、下载和重定向等特殊响应外，业务数据由 `ResponseWrapAdvice` 放入 Fun-AgentCore 的统一信封。下表“返回业务数据”列指信封中的 `data`，不再重复写 `Response<T>`。

已经返回 `Response<T>` 的接口不会再包装一层。例如 Skill 草稿创建、导入和版本提交的字符串结果直接在 `data` 中；当前 Springdoc 的这些 schema/example 可能显示双层包装，不能按该示例推断实际返回。

```json
{
  "code": "200",
  "data": {},
  "httpStatusCode": "200",
  "requestId": "...",
  "successResponse": true
}
```

可空字段可能省略。`void` 接口没有业务数据，部分接口实际返回 HTTP 200 空响应；客户端应允许空响应，不能统一假定必有 `data`。AG-UI 对话返回 SSE；OAuth 回调按表中说明返回重定向或登录结果。

### 1.3 分页有四种实际结构

| 场景 | 查询方式 | 业务数据结构 / 说明 |
|---|---|---|
| 常规 AgentCore 资源目录 | 查询 DTO 中的 `maxResults`、`nextToken` 等 | `AgentCorePageResult<T>`：`items`、`maxResults`、`nextToken`、`totalCount`；可空字段可能省略 |
| 本地管理列表、管理端 Agent 聚合 | 通常 `pageNumber`、`pageSize` | `PageResult<T>`：`items`、`pageNumber`、`pageSize`、`total`；用户组列表的**请求**使用 Spring `page`（从 0 开始）和 `size`，返回页码仍从 1 开始 |
| Skill | `pageNo`、`pageSize` | `SkillPageResult`：`pageItems`、`pageNumber`、`pagesAvailable`、`totalCount`；不能按普通资源的游标分页调用 |
| 对话历史 | `pageNumber`、`pageSize` | `AgentSessionSummaryPageResult` / `LlmSessionPageResult`：`data`、`pageNumber`、`pageSize`、`total`；加上信封后列表在 `data.data` |

用户端 `GET /api/developer/workspaces/{workspaceId}/agents` 会扫描三类 Agent 的全部上游分页、合并后按授权过滤，返回全量 `items`；没有分页查询入参。管理端对应聚合接口也扫描全量，但提供过滤和内存分页。三类独立 Agent 列表仍按各自查询 DTO 分页。用户资源列表过滤授权后，不保证返回上游总数；不要把当前页 `items.length` 当作总量。

Skill 的 `pagesAvailable` 保留上游分页信息，`pageItems` 则已按用户授权过滤，因此第一页或中间页可能为空。全量加载应按 `pagesAvailable` 遍历，不能用 `pageItems.length === 0` 判断查询结束。SELECTED 授权下 `totalCount` 会被清空；完整遍历并合并后的结果数才是本次实际取得的授权可见数量。

## 2. 用户登录与账号


### 2.1 邮箱登录、注册、账号和 SSO（14 项）

实现：`DeveloperAuthController`。

邮箱登录成功返回 `LoginSuccessResult`（成功文案），JWT 写入 Cookie。`POST /login/sso` 返回 `AuthResult`。注册和登录分开，注册支持可选 `userGroupId`，返回 `userId`、`email`；不自动作为登录结果使用。修改用户密码不要求旧密码；管理员改密使用自己的 DTO。

SSO、飞书和钉钉入口保留现有实现。正常 OAuth 回调需要相应登录方式已配置，且 `state` 必须来自先前授权请求并通过服务端缓存校验，不能随意填写。企业微信 `wecom-sso/callback` 为调试回调；正式登录使用第 2.2 节的企业微信 OAuth 接口。

| 方法 | 完整路径 | 用途 / 访问 | 入参（不重复列路径参数） | 返回业务数据 |
|---|---|---|---|---|
| POST | `/api/developer/login` | 邮箱+密码登录；免登录 | Body：`DeveloperLoginParam` | `LoginSuccessResult` |
| POST | `/api/developer/login/sso` | SSO 登录（前端已拿到 id_token 时调用）；免登录 | Body：`DeveloperSsoLoginParam` | `AuthResult` |
| GET | `/api/developer/auth/sso/authorize` | OIDC 授权码流：获取 IdP 授权 URL；免登录 | — | `OidcAuthorizeUrlResult` |
| GET | `/api/developer/auth/wecom-sso/callback` | 企业微信 SSO 调试回调；免登录 | Query：`code`（已配置企业微信时必填）<br>Query：`state`（可选，调试路由不校验） | 声明返回类型：`String` |
| GET | `/api/developer/auth/feishu/authorize` | 飞书网页 SSO：获取 QR SDK 参数；免登录 | — | `FeishuAuthorizeUrlResult` |
| GET | `/api/developer/auth/dingtalk/authorize` | 钉钉扫码 SSO：获取 DTFrameLogin 参数；免登录 | — | `DingtalkAuthorizeUrlResult` |
| GET | `/api/developer/auth/dingtalk-sso/callback` | 钉钉 OAuth 回调；免登录 | Query：`code`、`authCode`（至少一个非空）<br>Query：`state`（必填，业务校验）<br>Query：`ajax`（默认 `false`） | 默认 HTTP 302；`ajax=true` 返回 `OidcCallbackResult` |
| GET | `/api/developer/auth/feishu-sso/callback` | 飞书 OAuth 回调；免登录 | Query：`code`（必填，业务校验）<br>Query：`state`（必填，业务校验） | HTTP 302 重定向；写入登录 Cookie |
| GET | `/api/developer/auth/sso/callback` | OIDC 授权码流：IdP 回调入口；免登录 | Query：`code`（必填，业务校验）<br>Query：`state`（必填，业务校验） | HTTP 302 重定向；写入登录 Cookie |
| POST | `/api/developer/auth/send-register-code` | 发送注册验证码；免登录 | Body：`SendRegisterCodeParam` | 无业务数据 |
| POST | `/api/developer/register` | 用户注册；免登录 | Body：`DeveloperRegisterParam` | `DeveloperRegisterResult` |
| GET | `/api/developer/account` | 当前用户详情；已登录用户 | — | `DeveloperDetailResult` |
| PUT | `/api/developer/password` | 修改密码；已登录用户 | Body：`UpdateDeveloperPasswordParam` | 无业务数据 |
| POST | `/api/developer/logout` | 退出登录；已登录用户 | — | 无业务数据 |

### 2.2 企业微信登录（3 项）

实现：`WecomAuthController`。

内嵌扫码登录的 JSON 请求体为 `{"code":"..."}`，当前使用 `Map<String, String>` 接收。

| 方法 | 完整路径 | 用途 / 访问 | 入参（不重复列路径参数） | 返回业务数据 |
|---|---|---|---|---|
| GET | `/api/developer/auth/wecom/authorize` | 获取企业微信授权 URL；免登录 | — | `WecomAuthorizeUrlResult` |
| GET | `/api/developer/auth/wecom/callback` | 企业微信授权回调；免登录 | Query：`code`（必填，业务校验）<br>Query：`state`（必填，业务校验） | HTTP 302 重定向；写入登录 Cookie |
| POST | `/api/developer/auth/wecom/login` | 企业微信内嵌扫码登录；免登录 | Body：`Map<String, String>` | `AuthResult` |

## 3. 管理 API

本节除明确标注的管理员登录、初始化检查和初始化接口外，均需管理员身份。用户、用户组、认证、API Key、授权关系与配额主要由 Fun-AgentCore 本地数据库维护；资源目录、概览中的工作空间计数等需要读取云资源，不能将所有管理 API 一概视为不依赖云平台。

### 3.1 管理员账号（6 项）

实现：`AdministratorController`。

| 方法 | 完整路径 | 用途 / 访问 | 入参（不重复列路径参数） | 返回业务数据 |
|---|---|---|---|---|
| POST | `/api/admins/login` | 管理员登录；免登录 | Body：`LoginParam` | `AuthResult` |
| POST | `/api/admins/logout` | 管理员登出；管理员 | — | 无业务数据 |
| GET | `/api/admins/need-init` | 检查是否需要初始化管理员；免登录 | — | `Boolean` |
| POST | `/api/admins/init` | 初始化管理员；免登录 | Body：`CreateAdministratorParam` | `AdminResult` |
| PATCH | `/api/admins/password` | 管理员修改密码；管理员 | Body：`ResetPasswordParam` | 无业务数据 |
| GET | `/api/admins` | 获取当前登录管理员信息；管理员 | — | `AdminResult` |

### 3.2 管理员 API Key（4 项）

实现：`AdminApiKeyController`。

这是 Fun-AgentCore 的本地管理员 API Key 管理，与第 4 节的 ServiceEndpoint API Key 分开。

| 方法 | 完整路径 | 用途 | 入参（不重复列路径参数） | 返回业务数据 |
|---|---|---|---|---|
| POST | `/api/admins/api-keys` | 创建 API Key | Body：`CreateApiKeyParam` | `ApiKeyResult` |
| GET | `/api/admins/api-keys` | 获取 API Key 列表 | — | `List<ApiKeyResult>` |
| PATCH | `/api/admins/api-keys/{keyId}` | 更新 API Key | Body：`UpdateApiKeyParam` | `ApiKeyResult` |
| DELETE | `/api/admins/api-keys/{keyId}` | 删除 API Key | — | 无业务数据 |

### 3.3 用户管理与直接授权（16 项）

实现：`ManageUserController`。

创建用户的 `CreateUserParam` 可以同时初始化工作空间、资源授权和配额；也保留独立更新接口。`PUT .../workspaces` 全量替换该用户的直接工作空间授权；资源查询的 `workspaceId` 是 Query，资源更新的 `workspaceId` 在 Body。

必须先授予工作空间，再配置该工作空间中的资源范围。`ALL` 表示该工作空间所有资源；`SELECTED` 表示选择资源。用户创建的资源自动获得权限；管理员分配资源不占创建配额。`direct`、`inherited`、`effective` 分别表示直接授权、用户组继承授权和合并后的有效授权。

用户资源授权 PUT 要求该工作空间的 **effective=SELECTED**：只继承用户组的 SELECTED 也可以，不要求额外存在直接工作空间授权；effective=ALL（包括继承 ALL）时拒绝提交 `selectedResources`。用户组资源授权 PUT 同样要求本组该工作空间为 SELECTED，ALL 时拒绝维护资源清单。

CSV 导入支持 `用户名,邮箱地址,用户组名称`，可选增加 `初始密码`；按名称复用用户组，不存在时自动创建本地组。同批同名组复用同一条记录。同时支持 `username,email,userGroupId`（可选 `initialPassword`），其中组 ID 必须已存在；也支持英文 `userGroupName` 按名称导入。组名称与组 ID 列只能选择一种。密码留空时使用邮箱作为初始密码。支持 UTF-8 BOM、CSV 引号和换行；格式正确时返回任务的成功数及逐项失败原因，表头/CSV 格式错误时任务失败。CSV 不接受工作空间列；新建组不初始化工作空间、资源授权或配额，已有组的授权和配额保持不变。JSON 批量创建只接受用户组 ID。

| 方法 | 完整路径 | 用途 | 入参（不重复列路径参数） | 返回业务数据 |
|---|---|---|---|---|
| POST | `/api/manage/users` | 创建用户 | Body：`CreateUserParam` | `UserDetailResult` |
| POST | `/api/manage/users/batch` | 批量创建用户 | Body：`BatchCreateUserParam` | `BatchCreateUserResult` |
| POST | `/api/manage/users/import-csv` | 异步 CSV 批量导入用户 | Multipart：`file`（文件） | `Map<String, String>` |
| GET | `/api/manage/users` | 用户列表 | Query：`pageNumber`（默认 `1`）<br>Query：`pageSize`（默认 `10`）<br>Query：`username`（可选）<br>Query：`email`（可选） | `PageResult<UserListItemResult>` |
| GET | `/api/manage/users/lookup/by-username` | 按用户名查询用户 | Query：`username`（必填） | `UserDetailResult` |
| GET | `/api/manage/users/{id}` | 用户详情-基本信息 | — | `UserDetailResult` |
| GET | `/api/manage/users/{id}/workspaces/{workspaceId}/quota` | 获取用户在 Workspace 下的资源创建配额 | — | `UserWorkspaceQuotaResult` |
| GET | `/api/manage/users/{id}/resources` | 用户详情-资源权限 | Query：`workspaceId`（必填） | `WorkspaceResourceAuthorizationResult` |
| GET | `/api/manage/users/{id}/workspaces` | 用户详情-Workspace 权限 | — | `List<WorkspaceGrantResult>` |
| PUT | `/api/manage/users/{id}/resources` | 全量更新用户直接资源授权 | Body：`UpdateResourceGrantsParam` | 无业务数据 |
| PUT | `/api/manage/users/{id}/workspaces` | 全量更新用户直接 Workspace 授权 | Body：`UpdateWorkspaceGrantsParam` | 无业务数据 |
| PUT | `/api/manage/users/{id}/workspaces/{workspaceId}/quota` | 全量更新用户在 Workspace 下的资源创建配额 | Body：`UpdateUserWorkspaceQuotaParam` | `UserWorkspaceQuotaResult` |
| PATCH | `/api/manage/users/{id}/basic` | 更新用户基本信息 | Body：`UpdateUserBasicParam` | `UserDetailResult` |
| POST | `/api/manage/users/{id}/disable` | 禁用用户 | — | 无业务数据 |
| POST | `/api/manage/users/{id}/enable` | 启用用户 | — | 无业务数据 |
| DELETE | `/api/manage/users/{id}` | 删除用户 | — | 无业务数据 |

### 3.4 简要用户列表（1 项）

实现：`ManageSimpleUserController`。

| 方法 | 完整路径 | 用途 | 入参（不重复列路径参数） | 返回业务数据 |
|---|---|---|---|---|
| GET | `/api/manage/simple-users` | 简要用户列表 | Query：`pageNumber`（默认 `1`）<br>Query：`pageSize`（默认 `10`） | `PageResult<SimpleUserItemResult>` |

### 3.5 用户组管理、授权和成员配额（12 项）

实现：`UserGroupController`。

创建用户组也可用 `CreateUserGroupParam` 同时初始化工作空间、资源和成员默认配额。基础信息更新与授权更新分开；`PUT .../workspaces` 替换用户组工作空间授权。

`UpdateWorkspaceGrantsParam.workspaces[].workspaceName` 可省略：已有授权保留原名，新授权未传名称时以 `workspaceId` 保存，不要求调用方始终回传名称。

| 方法 | 完整路径 | 用途 | 入参（不重复列路径参数） | 返回业务数据 |
|---|---|---|---|---|
| POST | `/api/user-groups` | 创建用户组 | Body：`CreateUserGroupParam` | `UserGroupResult` |
| GET | `/api/user-groups` | 获取用户组列表 | Query：`QueryUserGroupParam`<br>Query：`page`、`size`（Spring Pageable） | `PageResult<UserGroupListItemResult>` |
| GET | `/api/user-groups/lookup/by-name` | 按名称查询用户组 | Query：`name`（必填） | `UserGroupResult` |
| GET | `/api/user-groups/{id}` | 获取用户组详情 | — | `UserGroupResult` |
| GET | `/api/user-groups/{id}/resources` | 获取用户组资源授权 | Query：`workspaceId`（必填） | `WorkspaceResourceAuthorizationResult` |
| GET | `/api/user-groups/{id}/workspaces` | 获取用户组 Workspace 授权 | — | `List<WorkspaceGrantResult>` |
| PUT | `/api/user-groups/{id}/resources` | 全量更新用户组资源授权 | Body：`UpdateResourceGrantsParam` | 无业务数据 |
| PUT | `/api/user-groups/{id}/basic` | 更新用户组基本信息 | Body：`UpdateUserGroupBasicParam` | `UserGroupResult` |
| PUT | `/api/user-groups/{id}/workspaces` | 全量更新用户组 Workspace 授权 | Body：`UpdateWorkspaceGrantsParam` | 无业务数据 |
| GET | `/api/user-groups/{id}/workspaces/{workspaceId}/quota` | 获取用户组在 Workspace 下的成员默认配额 | — | `WorkspaceGroupQuotaResult` |
| PUT | `/api/user-groups/{id}/workspaces/{workspaceId}/quota` | 全量更新用户组在 Workspace 下的成员默认配额 | Body：`UpdateUserWorkspaceQuotaParam` | `WorkspaceGroupQuotaResult` |
| DELETE | `/api/user-groups/{id}` | 删除用户组 | — | 无业务数据 |

### 3.6 系统默认创建配额（2 项）

实现：`ResourceQuotaSettingsController`。

配额按“用户 + 工作空间 + resourceType”计算创建资源数，普通用户只有查询入口。用户覆盖、用户组成员默认配额和系统默认配额分别由对应接口管理；系统默认接口是 PATCH 增量更新，用户/组的 PUT 是替换对应配置层。

`limit=-1` 表示不限制，`0` 表示不允许创建。当前资源类型字符串为 `ManagedAgent`、`CustomAgent`、`ExternalAgent`、`ModelConnection`、`Model`、`Credential`、`Mcp`、`MemoryStore`、`ServiceEndpoint`、`Skill`。知识库连接和记忆 MCP 都由 MCP 承载，不另造独立配额类型。

| 方法 | 完整路径 | 用途 | 入参（不重复列路径参数） | 返回业务数据 |
|---|---|---|---|---|
| GET | `/api/system/settings/resource-quota-defaults` | 查询 AgentCore 资源类型系统默认配额 | — | `SystemResourceQuotaDefaultsResult` |
| PATCH | `/api/system/settings/resource-quota-defaults` | 增量更新 AgentCore 资源类型系统默认配额 | Body：`UpdateUserWorkspaceQuotaParam` | `SystemResourceQuotaDefaultsResult` |

### 3.7 认证与第三方登录配置（10 项）

实现：`AuthConfigController`。

本地配置接口；邮件、SSO 或第三方平台是否能实际登录，仍取决于部署配置。企业微信可信域名文件的上传接口与第 5 节公开读取端点配套。

| 方法 | 完整路径 | 用途 | 入参（不重复列路径参数） | 返回业务数据 |
|---|---|---|---|---|
| GET | `/api/auth-config` | 获取当前认证配置 | — | `AuthConfigResult` |
| PUT | `/api/auth-config/allow-registration` | 更新用户注册登录配置 | Body：`UpdateAllowRegistrationParam` | `AllowRegistrationResult` |
| PUT | `/api/auth-config/sso` | 更新 SSO 单点登录配置 | Body：`UpdateSsoConfigParam` | `SsoConfigResult` |
| GET | `/api/auth-config/wecom` | 获取企业微信登录配置 | — | `WecomConfigResult` |
| PUT | `/api/auth-config/wecom` | 更新企业微信登录配置 | Body：`UpdateWecomConfigParam` | `WecomConfigResult` |
| GET | `/api/auth-config/feishu` | 获取飞书登录配置 | — | `FeishuConfigResult` |
| PUT | `/api/auth-config/feishu` | 更新飞书登录配置 | Body：`UpdateFeishuConfigParam` | `FeishuConfigResult` |
| GET | `/api/auth-config/dingtalk` | 获取钉钉登录配置 | — | `DingtalkConfigResult` |
| PUT | `/api/auth-config/dingtalk` | 更新钉钉登录配置 | Body：`UpdateDingtalkConfigParam` | `DingtalkConfigResult` |
| POST | `/api/auth-config/wecom/trusted-domain-verify` | 上传企业微信可信域名归属认证文件（须为 WW_*.txt，正文写入 web_properties，多机共享） | Multipart：`file`（文件） | `WecomTrustedDomainUploadResult` |

### 3.8 系统概览与设置（15 项）

实现：`SystemController`。

`/system/settings/auth/registration`、`/system/settings/auth/sso` 与 `/auth-config` 下相应接口都在当前代码中存在，本清单分别保留，不能因功能相近而省略。

邮件配置、数据库信息、公告等后端接口仍存在；前端隐藏不等于删除 API。高级配置按 `workspaceId + agentType` 管理，`agentType` 只支持 `ManagedAgent`、`CustomAgent`，不支持 `ExternalAgent`。

| 方法 | 完整路径 | 用途 | 入参（不重复列路径参数） | 返回业务数据 |
|---|---|---|---|---|
| GET | `/api/system/overview` | 查询系统概览 | — | `AdminOverviewResult` |
| GET | `/api/system/version` | 查询版本信息 | — | `List<VersionResult>` |
| GET | `/api/system/announcements` | 查询系统公告 | — | `List<AnnouncementItemResult>` |
| GET | `/api/system/settings/email` | 查询邮件配置 | — | `EmailConfigResult` |
| PUT | `/api/system/settings/email` | 更新邮件配置 | Body：`UpdateEmailConfigParam` | `EmailConfigResult` |
| POST | `/api/system/settings/email/test` | 发送测试邮件 | Query：`to`（可选） | 无业务数据 |
| GET | `/api/system/settings/credentials` | 查询 AgentCore SDK 凭证配置 | — | `CredentialsConfigResult` |
| PUT | `/api/system/settings/credentials` | 更新 AgentCore SDK 凭证配置 | Body：`UpdateCredentialsParam` | 无业务数据 |
| GET | `/api/system/settings/database` | 查询数据库配置 | — | `DatabaseConfigResult` |
| GET | `/api/system/settings/auth/registration` | 查询用户注册开关 | — | `AllowRegistrationResult` |
| PUT | `/api/system/settings/auth/registration` | 更新用户注册开关 | Body：`UpdateAllowRegistrationParam` | `AllowRegistrationResult` |
| GET | `/api/system/settings/auth/sso` | 查询 SSO 配置 | — | `SsoConfigResult` |
| PUT | `/api/system/settings/auth/sso` | 更新 SSO 配置 | Body：`UpdateSsoConfigParam` | `SsoConfigResult` |
| GET | `/api/system/workspaces/{workspaceId}/agent-settings` | 查询 Agent 高级配置选项 | Query：`agentType`（必填：`ManagedAgent` / `CustomAgent`） | `AgentAdvancedSettingsResult` |
| PUT | `/api/system/workspaces/{workspaceId}/agent-settings` | 更新 Agent 高级配置选项 | Query：`agentType`（必填：`ManagedAgent` / `CustomAgent`）<br>Body：`UpdateAgentAdvancedSettingsParam` | `AgentAdvancedSettingsResult` |

### 3.9 后台任务（2 项）

实现：`TaskProgressController`。

用于 CSV 等本地后台任务，不是 AgentCore 的 MemoryTask；两类任务接口分别列出。

| 方法 | 完整路径 | 用途 | 入参（不重复列路径参数） | 返回业务数据 |
|---|---|---|---|---|
| GET | `/api/manage/tasks` | 任务列表 | Query：`pageNumber`（默认 `1`）<br>Query：`pageSize`（默认 `10`）<br>Query：`type`（可选）<br>Query：`status`（可选）<br>Query：`phase`（可选）<br>Query：`progress`（可选） | `PageResult<BackgroundTaskItemResult>` |
| GET | `/api/manage/tasks/{taskId}` | 单个任务进度 | — | `BackgroundTaskItemResult` |

### 3.10 管理员资源目录（14 项）

实现：`ManageResourceController`。

目录用于管理员选择工作空间和分配资源。工作空间及资源查询读取 AgentCore；`/agents` 由 Fun-AgentCore 聚合三类 List API，并进行名称过滤和内存分页。其余目录按相应 DTO 查询。

这里只提供目录查询，没有管理员创建/更新/删除云工作空间的 HTTP 接口。`GET /manage/resources/workspaces` 与用户端本地授权工作空间列表语义不同。

| 方法 | 完整路径 | 用途 | 入参（不重复列路径参数） | 返回业务数据 |
|---|---|---|---|---|
| GET | `/api/manage/resources/workspaces` | 查询工作空间目录 | Query：`ListWorkspacesParam` | `AgentCorePageResult<WorkspaceListItemResult>` |
| GET | `/api/manage/resources/workspaces/{workspaceId}/agents` | 全量查询 Agent 目录并分页 | Query：`pageNumber`（默认 `1`）<br>Query：`pageSize`（默认 `20`）<br>Query：`name`（可选）<br>Query：`agentType`（可选） | `PageResult<AgentSummaryResult>` |
| GET | `/api/manage/resources/workspaces/{workspaceId}/managed-agents` | 查询 ManagedAgent 目录 | Query：`ListManagedAgentsParam` | `AgentCorePageResult<ManagedAgentListItemResult>` |
| GET | `/api/manage/resources/workspaces/{workspaceId}/custom-agents` | 查询 CustomAgent 目录 | Query：`ListCustomAgentsParam` | `AgentCorePageResult<CustomAgentListItemResult>` |
| GET | `/api/manage/resources/workspaces/{workspaceId}/external-agents` | 查询 ExternalAgent 目录 | Query：`ListExternalAgentsParam` | `AgentCorePageResult<ExternalAgentListItemResult>` |
| GET | `/api/manage/resources/workspaces/{workspaceId}/service-endpoints` | 查询 ServiceEndpoint 目录 | Query：`ListServiceEndpointsParam` | `AgentCorePageResult<ServiceEndpointListItemResult>` |
| GET | `/api/manage/resources/workspaces/{workspaceId}/model-connections` | 查询模型连接目录 | Query：`ListModelConnectionsParam` | `AgentCorePageResult<ModelConnectionListItemResult>` |
| GET | `/api/manage/resources/workspaces/{workspaceId}/models` | 查询模型目录 | Query：`ListModelsParam` | `AgentCorePageResult<ModelListItemResult>` |
| GET | `/api/manage/resources/workspaces/{workspaceId}/credentials` | 查询凭据目录 | Query：`ListCredentialsParam` | `AgentCorePageResult<CredentialListItemResult>` |
| GET | `/api/manage/resources/workspaces/{workspaceId}/mcp-servers` | 查询 MCP Server 目录 | Query：`ListMcpsParam` | `AgentCorePageResult<McpListItemResult>` |
| GET | `/api/manage/resources/workspaces/{workspaceId}/knowledge-base-connections` | 查询知识库连接目录 | Query：`ListKnowledgeBaseConnectionsParam` | `AgentCorePageResult<KnowledgeBaseConnectionResult>` |
| GET | `/api/manage/resources/workspaces/{workspaceId}/knowledge-bases` | 查询原生知识库目录（`AdminKnowledgeBaseController`） | Query：`ListKnowledgeBasesParam` | `AgentCorePageResult<KnowledgeBaseResult>` |
| GET | `/api/manage/resources/workspaces/{workspaceId}/skills` | 查询 Skill 目录 | Query：`ListSkillsParam` | `SkillPageResult` |
| GET | `/api/manage/resources/workspaces/{workspaceId}/memorystores` | 查询 MemoryStore 目录 | Query：`ListMemoryStoresParam` | `AgentCorePageResult<MemoryStoreListItemResult>` |

### 3.11 高级配置云资源目录（10 项）

实现：`AdminInfrastructureResourceController`。

查询 OSS、SLS、VPC/ECS 和 NAS 的资源目录，使用系统已保存的凭证和地域，仅允许管理员访问。接口不创建或修改云资源；高级预配置仍按工作空间保存。凭证更新会清理 OSS/SLS 客户端缓存。

| 方法 | 完整路径 | 用途 | 入参（不重复列路径参数） | 返回业务数据 |
|---|---|---|---|---|
| GET | `/api/system/settings/agent-advanced/oss-buckets` | 当前地域 Bucket 名称，遍历全部上游分页并过滤地域 | — | `List<String>` |
| GET | `/api/system/settings/agent-advanced/sls-projects` | 当前地域 SLS 项目，遍历全部上游分页 | — | `List<SlsProjectItemResult>` |
| GET | `/api/system/settings/agent-advanced/sls-logstores` | 指定项目的全部 Logstore | Query：`project`（必填且非空） | `List<String>` |
| GET | `/api/system/settings/agent-advanced/vpcs` | 当前地域 VPC | — | `List<VpcItemResult>` |
| GET | `/api/system/settings/agent-advanced/vswitches` | 指定 VPC 下的交换机 | Query：`vpcId`（必填且非空） | `List<VSwitchItemResult>` |
| GET | `/api/system/settings/agent-advanced/security-groups` | 指定 VPC 下的安全组 | Query：`vpcId`（必填且非空） | `List<SecurityGroupItemResult>` |
| GET | `/api/system/settings/agent-advanced/public-nat` | 指定 VPC 是否存在状态可用的公网 NAT 网关；不保证 SNAT 配置或公网连通 | Query：`vpcId`（必填且非空） | `PublicNatCheckResult` |
| GET | `/api/system/settings/agent-advanced/nas-mount-targets` | 指定 VPC 下的普通 NAS 挂载点 | Query：`vpcId`（必填且非空） | `List<NasMountTargetResult>` |
| GET | `/api/system/settings/agent-advanced/agenticfs-file-systems` | 当前地域 AgenticFS 文件系统（standard NAS 中 StorageType=Agentic） | — | `List<AgenticFsFileSystemResult>` |
| GET | `/api/system/settings/agent-advanced/agenticfs-access-points` | 指定文件系统的 AgenticSpace 接入点候选 | Query：`fileSystemId`、`vpcId`（均必填且非空） | `List<AgenticFsAccessPointResult>` |

上述列表接口由后端遍历分页后返回数组，不使用 `AgentCorePageResult`。云请求失败或分页异常返回错误，不伪装成空列表。接口不回传凭证。

`AgenticFsAccessPointResult` 返回 `accessPointId`、`accessPointName`、`fileSystemId`、`agenticSpaceId`、`domainName`、`vpcId`、`vSwitchId`、`status`、`enabledRam`、`selectable` 和 `unavailableReason`。只有 active、开启 RAM 且与所选 VPC 匹配的候选标为 selectable；缺少 AgenticSpaceId/域名的普通接入点不作为 AgenticFS 候选。selectable 不表示已通过 AgentCore 工作空间的挂载 RAM 授权，实际使用仍需单独校验。普通 NAS 挂载点与 AgenticFS 接入点不能互相替代。

## 4. 用户工作空间、资源和对话 API

本节接口均需已登录用户身份，并在指定工作空间的授权边界内执行。后端提供 External Agent、代码包、端点和 API Key 等接口，普通用户页面展示其中面向普通用户的功能。

### 4.1 可访问工作空间、详情与当前配额（3 项）

实现：`DeveloperAgentCoreWorkspaceController`。

工作空间列表返回 Fun-AgentCore 的授权视图 `WorkspaceGrantResult`，不是原样转发 AgentCore `ListWorkspaces`；当前工作空间由每次资源请求的路径指定，没有 `resource-storage-workspace` 或用户空间 API。

`GET /api/developer/workspaces` 仅查询 Fun-AgentCore 本地授权，不调用 AgentCore，不增加网络字段。网络信息由 `GET /api/developer/workspaces/{workspaceId}` 单独提供：先校验当前用户的工作空间权限，再调用 AgentCore `GetWorkspace`，返回 Fun-AgentCore 自有 `WorkspaceResult`。创建页只查询当前工作空间，编辑页打开编辑时按需查询；云端详情失败不影响本地授权列表，VPC 开关保持禁用并可单独重试。切换工作空间时丢弃旧请求结果。

详情 DTO 字段对齐 SDK `GetWorkspaceResponseBody.Data`：`workspaceId`、`name`、`tenantId`、`regionId`、`status`、`statusReason`、`createTime`、`authorizationStatus`、`bucketName`、`storageType`、`networkConfiguration`。网络配置包含 `privateIngressEnabled`、`publicIngressEnabled`、`publicEgressEnabled`、`publicEgressIp` 和 `vpc`（`enabled`、`vpcId`、`vSwitchIds`）。字段均按云端实际数据返回，可空字段可能省略；成功详情未提供 VPC 绑定也视为未绑定。网络元数据不写入 Fun-AgentCore 授权表。

| 方法 | 完整路径 | 用途 | 入参（不重复列路径参数） | 返回业务数据 |
|---|---|---|---|---|
| GET | `/api/developer/workspaces` | 查询当前用户的工作空间 | — | `List<WorkspaceGrantResult>` |
| GET | `/api/developer/workspaces/{workspaceId}` | 查询已授权工作空间详情，对齐 AgentCore `GetWorkspace` | — | `WorkspaceResult` |
| GET | `/api/developer/workspaces/{workspaceId}/quota` | 查询当前用户的工作空间资源配额 | — | `UserWorkspaceQuotaResult` |

### 4.2 三类 Agent 聚合（1 项）

实现：`DeveloperAgentCoreAgentController`。

Fun-AgentCore 自己封装全量聚合，分别扫描 AgentCore `ListManagedAgents`、`ListCustomAgents`、`ListExternalAgents`；不要求上游存在 `ListAllAgents`。

| 方法 | 完整路径 | 用途 | 入参（不重复列路径参数） | 返回业务数据 |
|---|---|---|---|---|
| GET | `/api/developer/workspaces/{workspaceId}/agents` | 聚合查询三类 Agent | — | `AgentCorePageResult<AgentSummaryResult>` |

### 4.3 托管 Harness Agent（5 项）

实现：`DeveloperAgentCoreAgentController`。

提供 AgentCore ManagedAgent 的 List/Create/Get/Update/Delete 操作；更新方法是 PATCH。

| 方法 | 完整路径 | 用途 | 入参（不重复列路径参数） | 返回业务数据 |
|---|---|---|---|---|
| GET | `/api/developer/workspaces/{workspaceId}/managed-agents` | 查询 ManagedAgent | Query：`ListManagedAgentsParam` | `AgentCorePageResult<ManagedAgentListItemResult>` |
| POST | `/api/developer/workspaces/{workspaceId}/managed-agents` | 创建 ManagedAgent | Query：`clientToken`（可选）<br>Body：`CreateManagedAgentParam` | `CreateManagedAgentResult` |
| GET | `/api/developer/workspaces/{workspaceId}/managed-agents/{agentId}` | 查询 ManagedAgent 详情 | — | `ManagedAgentResult` |
| PATCH | `/api/developer/workspaces/{workspaceId}/managed-agents/{agentId}` | 更新 ManagedAgent | Query：`clientToken`（可选）<br>Body：`UpdateManagedAgentParam` | `UpdateManagedAgentResult` |
| DELETE | `/api/developer/workspaces/{workspaceId}/managed-agents/{agentId}` | 删除 ManagedAgent | — | 无业务数据 |

### 4.4 自定义镜像 Agent（5 项）

实现：`DeveloperAgentCoreAgentController`。

提供 AgentCore CustomAgent 的 List/Create/Get/Update/Delete 操作；更新方法是 PATCH。普通用户前端使用容器镜像创建方式，后端同时提供代码包 API。

| 方法 | 完整路径 | 用途 | 入参（不重复列路径参数） | 返回业务数据 |
|---|---|---|---|---|
| GET | `/api/developer/workspaces/{workspaceId}/custom-agents` | 查询 CustomAgent | Query：`ListCustomAgentsParam` | `AgentCorePageResult<CustomAgentListItemResult>` |
| POST | `/api/developer/workspaces/{workspaceId}/custom-agents` | 创建 CustomAgent | Query：`clientToken`（可选）<br>Body：`CreateCustomAgentParam` | `CreateCustomAgentResult` |
| GET | `/api/developer/workspaces/{workspaceId}/custom-agents/{agentId}` | 查询 CustomAgent 详情 | — | `CustomAgentResult` |
| PATCH | `/api/developer/workspaces/{workspaceId}/custom-agents/{agentId}` | 更新 CustomAgent | Query：`clientToken`（可选）<br>Body：`UpdateCustomAgentParam` | `UpdateCustomAgentResult` |
| DELETE | `/api/developer/workspaces/{workspaceId}/custom-agents/{agentId}` | 删除 CustomAgent | — | 无业务数据 |

### 4.5 External Agent（后端保留）（7 项）

实现：`DeveloperAgentCoreAgentController`。

提供 AgentCore ExternalAgent 的 List/Create/Get/Update/Delete 操作，以及 Bootstrap 网络选项和一次性 Token；当前普通用户页面不展示该类型。

| 方法 | 完整路径 | 用途 | 入参（不重复列路径参数） | 返回业务数据 |
|---|---|---|---|---|
| GET | `/api/developer/workspaces/{workspaceId}/external-agents` | 查询 ExternalAgent | Query：`ListExternalAgentsParam` | `AgentCorePageResult<ExternalAgentListItemResult>` |
| POST | `/api/developer/workspaces/{workspaceId}/external-agents` | 创建 ExternalAgent | Query：`clientToken`（可选）<br>Body：`CreateExternalAgentParam` | `CreateExternalAgentResult` |
| GET | `/api/developer/workspaces/{workspaceId}/external-agents/{agentId}` | 查询 ExternalAgent 详情 | — | `ExternalAgentResult` |
| PATCH | `/api/developer/workspaces/{workspaceId}/external-agents/{agentId}` | 更新 ExternalAgent | Query：`clientToken`（可选）<br>Body：`UpdateExternalAgentParam` | `UpdateExternalAgentResult` |
| DELETE | `/api/developer/workspaces/{workspaceId}/external-agents/{agentId}` | 删除 ExternalAgent | — | 无业务数据 |
| GET | `/api/developer/workspaces/{workspaceId}/external-agents/{agentId}/bootstrap/options` | 查询 ExternalAgent Bootstrap 网络选项 | — | `ExternalAgentBootstrapOptionsResult` |
| POST | `/api/developer/workspaces/{workspaceId}/external-agents/{agentId}/bootstrap/create` | 创建 ExternalAgent 一次性 Bootstrap Token | Body：`CreateExternalAgentBootstrapTokenParam` | `CreateExternalAgentBootstrapTokenResult` |

### 4.6 模型连接与模型（10 项）

实现：`DeveloperAgentCoreModelController`。

模型连接与模型是两组资源，各有 5 个接口，分别调用 AgentCore 对应操作，更新是 PATCH。`ListModelsParam.connectionId` 是 Query 字段；广场展示模型连接。

| 方法 | 完整路径 | 用途 | 入参（不重复列路径参数） | 返回业务数据 |
|---|---|---|---|---|
| GET | `/api/developer/workspaces/{workspaceId}/model-connections` | 查询 ModelConnection | Query：`ListModelConnectionsParam` | `AgentCorePageResult<ModelConnectionListItemResult>` |
| POST | `/api/developer/workspaces/{workspaceId}/model-connections` | 创建 ModelConnection | Query：`clientToken`（可选）<br>Body：`CreateModelConnectionParam` | `CreateModelConnectionResult` |
| GET | `/api/developer/workspaces/{workspaceId}/model-connections/{connectionId}` | 查询 ModelConnection 详情 | — | `ModelConnectionResult` |
| PATCH | `/api/developer/workspaces/{workspaceId}/model-connections/{connectionId}` | 更新 ModelConnection | Query：`clientToken`（可选）<br>Body：`UpdateModelConnectionParam` | `UpdateModelConnectionResult` |
| DELETE | `/api/developer/workspaces/{workspaceId}/model-connections/{connectionId}` | 删除 ModelConnection | — | 无业务数据 |
| GET | `/api/developer/workspaces/{workspaceId}/models` | 查询 Model | Query：`ListModelsParam` | `AgentCorePageResult<ModelListItemResult>` |
| POST | `/api/developer/workspaces/{workspaceId}/models` | 创建 Model | Query：`clientToken`（可选）<br>Body：`CreateModelParam` | `CreateModelResult` |
| GET | `/api/developer/workspaces/{workspaceId}/models/{modelId}` | 查询 Model 详情 | — | `ModelResult` |
| PATCH | `/api/developer/workspaces/{workspaceId}/models/{modelId}` | 更新 Model | Query：`clientToken`（可选）<br>Body：`UpdateModelParam` | `UpdateModelResult` |
| DELETE | `/api/developer/workspaces/{workspaceId}/models/{modelId}` | 删除 Model | — | 无业务数据 |

### 4.7 凭据（5 项）

实现：`DeveloperAgentCoreCredentialController`。

提供 AgentCore Credential 对应操作；更新方法是 PUT。

| 方法 | 完整路径 | 用途 | 入参（不重复列路径参数） | 返回业务数据 |
|---|---|---|---|---|
| GET | `/api/developer/workspaces/{workspaceId}/credentials` | 查询 Credential | Query：`ListCredentialsParam` | `AgentCorePageResult<CredentialListItemResult>` |
| POST | `/api/developer/workspaces/{workspaceId}/credentials` | 创建 Credential | Query：`clientToken`（可选）<br>Body：`CreateCredentialParam` | `CreateCredentialResult` |
| GET | `/api/developer/workspaces/{workspaceId}/credentials/{credentialId}` | 查询 Credential 详情 | — | `CredentialResult` |
| PUT | `/api/developer/workspaces/{workspaceId}/credentials/{credentialId}` | 更新 Credential | Query：`clientToken`（可选）<br>Body：`UpdateCredentialParam` | `UpdateCredentialResult` |
| DELETE | `/api/developer/workspaces/{workspaceId}/credentials/{credentialId}` | 删除 Credential | — | 无业务数据 |

### 4.8 工具（MCP）（6 项）

实现：`DeveloperAgentCoreMcpController`。

对应 AgentCore `ListMcps`、`CreateMcp`、`GetMcp`、`UpdateMcp`、`DeleteMcp` 和 `ListMcpTools`。工具详情与更新使用 `mcpServerId`，更新是 PUT；没有单独的 Function Call 或组合工具接口。

| 方法 | 完整路径 | 用途 | 入参（不重复列路径参数） | 返回业务数据 |
|---|---|---|---|---|
| GET | `/api/developer/workspaces/{workspaceId}/mcp-servers` | 查询 MCP Server | Query：`ListMcpsParam` | `AgentCorePageResult<McpListItemResult>` |
| POST | `/api/developer/workspaces/{workspaceId}/mcp-servers` | 创建 MCP Server | Query：`clientToken`（可选）<br>Body：`CreateMcpParam` | `CreateMcpResult` |
| GET | `/api/developer/workspaces/{workspaceId}/mcp-servers/{mcpServerId}` | 查询 MCP Server 详情 | — | `McpResult` |
| PUT | `/api/developer/workspaces/{workspaceId}/mcp-servers/{mcpServerId}` | 更新 MCP Server | Query：`clientToken`（可选）<br>Body：`UpdateMcpParam` | 无业务数据 |
| DELETE | `/api/developer/workspaces/{workspaceId}/mcp-servers/{mcpServerId}` | 删除 MCP Server | — | 无业务数据 |
| GET | `/api/developer/workspaces/{workspaceId}/mcp-servers/{mcpServerId}/tools` | 查询 MCP Tool | Query：`ListMcpToolsParam` | `AgentCorePageResult<McpToolListItemResult>` |

### 4.9 MCP 模板与安装（4 项）

实现：`DeveloperAgentCoreMcpMarketController`。

读取 AgentCore 公共 MCP 市场模板，安装走 `InstallMcpMarketItem`，并由 Fun-AgentCore 补上授权和创建配额。仅当模板标记为 `KNOWLEDGE_BASE`、输入 Schema 声明执行角色字段，且调用方没有填写该字段时，安装服务才补入默认执行角色；其他模板不会统一注入。`templateVersion` 是安装接口的必填 Query；记忆模板查询是 Fun-AgentCore 按当前地域配置选择模板。

| 方法 | 完整路径 | 用途 | 入参（不重复列路径参数） | 返回业务数据 |
|---|---|---|---|---|
| GET | `/api/developer/workspaces/{workspaceId}/mcp-market/items` | 查询 MCP 市场模板 | Query：`ListMcpMarketItemsParam` | `AgentCorePageResult<McpMarketItemResult>` |
| GET | `/api/developer/workspaces/{workspaceId}/mcp-market/items/{marketItemId}` | 查询 MCP 市场模板详情与配置表单 | — | `McpMarketItemResult` |
| GET | `/api/developer/workspaces/{workspaceId}/mcp-market/memory-template` | 查询当前部署配置的记忆 MCP 模板 | — | `McpMarketItemResult` |
| POST | `/api/developer/workspaces/{workspaceId}/mcp-market/items/{marketItemId}/install` | 安装 MCP 市场模板 | Query：`templateVersion`（必填）<br>Query：`clientToken`（可选）<br>Body：`InstallMcpMarketItemParam` | `InstallMcpMarketItemResult` |

### 4.10 知识库连接（1 项）

实现：`DeveloperAgentCoreKnowledgeBaseConnectionController`。

这是 Fun-AgentCore 从 AgentCore MCP 列表中筛选知识库连接的视图，没有对应的独立 AgentCore 知识库连接 CRUD 操作。

创建连接：查询市场模板并调用第 4.9 节安装接口；详情：调用第 4.8 节 MCP 详情；删除：调用第 4.8 节 MCP 删除。知识库视图和工具视图引用同一个 MCP，不是两份资源。当前没有独立 `POST/PATCH/DELETE /knowledge-base-connections`；原生知识库、文档、分片和导入 API 见第 4.19、4.20 节。

| 方法 | 完整路径 | 用途 | 入参（不重复列路径参数） | 返回业务数据 |
|---|---|---|---|---|
| GET | `/api/developer/workspaces/{workspaceId}/knowledge-base-connections` | 查询知识库连接 | Query：`ListKnowledgeBaseConnectionsParam` | `AgentCorePageResult<KnowledgeBaseConnectionResult>` |

### 4.11 Skill 及版本（9 项）

实现：`DeveloperAgentCoreSkillController`。

提供 AgentCore Skill 草稿、版本提交/发布/重建、详情及删除操作。`CreateSkillDraft` 和 `SubmitSkillVersion` 的业务返回为字符串，`Publish/Redraft/Delete` 无业务数据；返回类型按各操作分别定义。

| 方法 | 完整路径 | 用途 | 入参（不重复列路径参数） | 返回业务数据 |
|---|---|---|---|---|
| POST | `/api/developer/workspaces/{workspaceId}/skills` | 创建 Skill 或版本草稿 | Body：`CreateSkillDraftParam` | `String` |
| DELETE | `/api/developer/workspaces/{workspaceId}/skills/{skillName}` | 删除 Skill | — | 无业务数据 |
| DELETE | `/api/developer/workspaces/{workspaceId}/skills/{skillName}/draft` | 删除 Skill 草稿 | — | 无业务数据 |
| POST | `/api/developer/workspaces/{workspaceId}/skills/{skillName}/versions/{skillVersion}/actions/submit` | 提交 Skill 版本 | Body 可省略：`SubmitSkillVersionParam` | `String` |
| POST | `/api/developer/workspaces/{workspaceId}/skills/{skillName}/versions/{skillVersion}/actions/publish` | 发布 Skill 版本 | Body 可省略：`PublishSkillVersionParam` | 无业务数据 |
| POST | `/api/developer/workspaces/{workspaceId}/skills/{skillName}/versions/{skillVersion}/actions/redraft` | 将 Skill 版本重新转为草稿 | Body 可省略：`RedraftSkillVersionParam` | 无业务数据 |
| GET | `/api/developer/workspaces/{workspaceId}/skills` | 查询 Skill | Query：`ListSkillsParam` | `SkillPageResult` |
| GET | `/api/developer/workspaces/{workspaceId}/skills/{skillName}` | 查询 Skill 详情 | — | `SkillResult` |
| GET | `/api/developer/workspaces/{workspaceId}/skills/{skillName}/versions/{skillVersion}` | 查询 Skill 版本详情 | — | `SkillVersionResult` |

### 4.12 Skill 上传与导入（4 项）

实现：`DeveloperAgentCoreSkillActionController`。

用户页面通过 Fun-AgentCore multipart 接口上传 ZIP，由后端调用 AgentCore `GetSkillImportFileUrl`、向签名地址传输文件并调用 `PrecheckSkillUploadViaOss`，返回 `ossObjectName` 和 `items`，不创建 Skill 或覆盖草稿。用户确认预检结果后，再调用 `UploadSkillViaOss` 导入；导入时仍由后端重新校验预检、资源授权和创建配额。OSS 的错误正文、错误码、HTTP 状态和 RequestId 保留。

API/CLI 调用方可通过申请地址、直传、预检、导入接口操作。multipart 上传接口的字段 `file` 为 ZIP 文件；单文件受服务端 multipart 上限及 AgentCore 返回的 `maxSize` 共同限制，`maxSize` 的纯数字字符串表示字节数。

| 方法 | 完整路径 | 用途 | 入参（不重复列路径参数） | 返回业务数据 |
|---|---|---|---|---|
| POST | `/api/developer/workspaces/{workspaceId}/skill-actions/upload` | 经 Fun-AgentCore 上传 Skill 代码包并预检；须有当前工作空间权限，不计创建额度 | Multipart：`file`（ZIP 文件，必填） | `SkillFileUploadResult`：`ossObjectName`、`items: List<SkillUploadPrecheckResult>` |
| GET | `/api/developer/workspaces/{workspaceId}/skill-actions/get-import-file-url` | 获取 Skill 代码包上传地址 | Query：`GetSkillImportFileUrlParam` | `SkillImportFileUrlResult` |
| POST | `/api/developer/workspaces/{workspaceId}/skill-actions/precheck-upload-via-oss` | 预检 Skill 代码包 | Body：`PrecheckSkillUploadViaOssParam` | `List<SkillUploadPrecheckResult>` |
| POST | `/api/developer/workspaces/{workspaceId}/skill-actions/upload-via-oss` | 导入 Skill 或覆盖草稿内容 | Body：`UploadSkillViaOssParam` | `String` |

### 4.13 记忆、记忆项和记忆 MCP（24 项）

实现：`DeveloperAgentCoreMemoryController`。

23 个记忆资源接口通过 AgentCore OpenSDK 3.10.0 调用，覆盖记忆空间、记忆项、来源会话、提取规则和任务；另有 `POST .../mcp`，是 Fun-AgentCore 组织官方模板安装的启用链路。创建记忆不等于已经启用记忆 MCP。详细字段和调用顺序见[本节详细说明](#memory-api-details)。

当前只有 `POST /memorystores/{memoryStoreName}/mcp` 这个专门的启用端点。MCP 本身的详情和关闭/删除使用第 4.8 节工具 API，不虚构同路径的 GET/DELETE。应用作用域属于记忆查询/搜索条件，不是额外的授权层级。

| 方法 | 完整路径 | 用途 | 入参（不重复列路径参数） | 返回业务数据 |
|---|---|---|---|---|
| GET | `/api/developer/workspaces/{workspaceId}/memorystores` | 查询 MemoryStore | Query：`ListMemoryStoresParam` | `AgentCorePageResult<MemoryStoreListItemResult>` |
| POST | `/api/developer/workspaces/{workspaceId}/memorystores` | 创建 MemoryStore | Query：`clientToken`（可选）<br>Body：`CreateMemoryStoreParam` | `CreateMemoryStoreResult` |
| GET | `/api/developer/workspaces/{workspaceId}/memorystores/{memoryStoreName}` | 查询 MemoryStore 详情 | — | `MemoryStoreResult` |
| PUT | `/api/developer/workspaces/{workspaceId}/memorystores/{memoryStoreName}` | 更新 MemoryStore | Query：`clientToken`（可选）<br>Body：`UpdateMemoryStoreParam` | `UpdateMemoryStoreResult` |
| POST | `/api/developer/workspaces/{workspaceId}/memorystores/{memoryStoreName}/mcp` | 为 MemoryStore 启动官方 MCP 服务 | Query：`clientToken`（可选） | `InstallMcpMarketItemResult` |
| DELETE | `/api/developer/workspaces/{workspaceId}/memorystores/{memoryStoreName}` | 删除 MemoryStore | — | `DeleteMemoryStoreResult`，包含资源和删除状态 |
| POST | `/api/developer/workspaces/{workspaceId}/memorystores/{memoryStoreName}/memories` | 添加 Memory | Body：`AddMemoriesParam` | `AddMemoriesResult` |
| GET | `/api/developer/workspaces/{workspaceId}/memorystores/{memoryStoreName}/memories` | 查询 Memory 列表 | Query：`ListMemoriesParam` | `AgentCorePageResult<MemoryListItemResult>` |
| POST | `/api/developer/workspaces/{workspaceId}/memorystores/{memoryStoreName}/memories/search` | 搜索 Memory | Body：`SearchMemoriesParam` | `SearchMemoriesResult` |
| GET | `/api/developer/workspaces/{workspaceId}/memorystores/{memoryStoreName}/memories/{memoryId}` | 查询 Memory 详情 | — | `MemoryResult` |
| PUT | `/api/developer/workspaces/{workspaceId}/memorystores/{memoryStoreName}/memories/{memoryId}` | 更新 Memory | Body：`UpdateMemoryParam` | `UpdateMemoryResult` |
| DELETE | `/api/developer/workspaces/{workspaceId}/memorystores/{memoryStoreName}/memories/{memoryId}` | 删除 Memory | — | 无业务数据 |
| GET | `/api/developer/workspaces/{workspaceId}/memorystores/{memoryStoreName}/memory-tasks/{taskId}` | 查询 Memory 任务 | — | `MemoryTaskResult` |
| GET | `/api/developer/workspaces/{workspaceId}/memorystores/{memoryStoreName}/sessions` | 查询记忆来源会话 | Query：`ListMemorySessionsParam` | `AgentCorePageResult<MemorySessionListItemResult>` |
| GET | `/api/developer/workspaces/{workspaceId}/memorystores/{memoryStoreName}/messages` | 查询记忆来源会话消息 | Query：`ListMemorySessionMessagesParam`，`sessionId` 必填，`userId` / `agentId` 至少一个 | `AgentCorePageResult<MemorySessionMessageListItemResult>`，无 `totalCount` |
| DELETE | `/api/developer/workspaces/{workspaceId}/memorystores/{memoryStoreName}/memory-sessions/{sessionId}` | 删除记忆来源会话及其事件历史 | Query：`DeleteMemorySessionParam` | 无业务数据 |
| POST | `/api/developer/workspaces/{workspaceId}/memorystores/{memoryStoreName}/memory-rules` | 创建记忆提取规则 | Body：`CreateMemoryRuleParam` | `CreateMemoryRuleResult` |
| GET | `/api/developer/workspaces/{workspaceId}/memorystores/{memoryStoreName}/memory-rules` | 查询记忆提取规则 | Query：`ListMemoryRulesParam` | `AgentCorePageResult<MemoryRuleListItemResult>` |
| GET | `/api/developer/workspaces/{workspaceId}/memorystores/{memoryStoreName}/memory-rules/{ruleId}` | 查询记忆提取规则详情和执行统计 | — | `MemoryRuleResult` |
| PUT | `/api/developer/workspaces/{workspaceId}/memorystores/{memoryStoreName}/memory-rules/{ruleId}` | 更新记忆提取规则 | Body：`UpdateMemoryRuleParam` | `UpdateMemoryRuleResult` |
| DELETE | `/api/developer/workspaces/{workspaceId}/memorystores/{memoryStoreName}/memory-rules/{ruleId}` | 删除记忆提取规则 | — | 无业务数据 |
| GET | `/api/developer/workspaces/{workspaceId}/memorystores/{memoryStoreName}/memory-tasks` | 查询指定规则的记忆提取任务 | Query：`ListMemoryTasksParam`，`ruleId` 必填 | `AgentCorePageResult<MemoryTaskListItemResult>` |
| POST | `/api/developer/workspaces/{workspaceId}/memorystores/{memoryStoreName}/memory-tasks/{taskId}/actions/retry` | 重试失败的记忆提取任务 | — | `RetryMemoryTaskResult` |
| POST | `/api/developer/workspaces/{workspaceId}/memorystores/{memoryStoreName}/memories/{memoryId}/actions/revoke` | 撤回记忆并保留内容 | — | 无业务数据 |

<a id="memory-api-details"></a>

#### 4.13.1 范围和约定

本节对应 `DeveloperAgentCoreMemoryController` 的 23 个记忆资源接口，通过 AgentCore OpenSDK `com.aliyun:agentcore20260804:3.10.0` 调用。请求、响应均为 Fun-AgentCore 自有 DTO，字段名、类型和嵌套结构对应该 SDK 的业务模型，不向调用方返回 SDK 对象或 SDK 响应信封。

路径缩写：

```text
M = /api/developer/workspaces/{workspaceId}/memorystores
MS = M/{memoryStoreName}
```

所有路径参数必填。记忆空间后续操作按 `memoryStoreName` 定位，不把 `memoryStoreId` 作为路径中的名称。会话、规则、任务和记忆项分别使用 `sessionId`、`ruleId`、`taskId`、`memoryId`。

所有接口要求用户登录和工作空间权限；子资源操作在调用 SDK 前检查父记忆空间的资源权限。创建记忆空间计入 `MemoryStore` 创建配额并自动授予权限；记忆项、规则、会话和提取任务不单独计算资源创建配额。`scope` 中的业务用户、Agent、团队和会话维度用于数据筛选，不替代 Fun-AgentCore 用户或工作空间授权。

响应使用 Fun-AgentCore 统一信封，表中列出的是 `data` 的业务类型。列表使用 `AgentCorePageResult<T>`：`items`、`maxResults`、`nextToken`、`totalCount`。上游未返回的可空字段省略；来源会话消息列表没有 `totalCount`。SELECTED 授权下，记忆空间列表过滤当前页、保留上游游标并省略总数，空页不代表结束。

DTO 的未填写字段保持省略，由 AgentCore 应用默认值和业务校验。布尔值 `false` 和空字符串按原值发送。下层错误沿用现有错误处理，保留平台错误码、消息和请求 ID。

#### 4.13.2 SDK 操作对应

##### 4.13.2.1 记忆空间（5 项）

| 方法 | 路径 | AgentCore Action | 请求 | 返回业务数据 |
|---|---|---|---|---|
| GET | `M` | `ListMemoryStores` | Query：`ListMemoryStoresParam` | `AgentCorePageResult<MemoryStoreListItemResult>` |
| POST | `M` | `CreateMemoryStore` | Body：`CreateMemoryStoreParam`；Query：`clientToken`（可选） | `CreateMemoryStoreResult` |
| GET | `MS` | `GetMemoryStore` | — | `MemoryStoreResult` |
| PUT | `MS` | `UpdateMemoryStore` | Body：`UpdateMemoryStoreParam`；Query：`clientToken`（可选） | `UpdateMemoryStoreResult` |
| DELETE | `MS` | `DeleteMemoryStore` | — | `DeleteMemoryStoreResult` |

##### 4.13.2.2 记忆项（7 项）

| 方法 | 路径 | AgentCore Action | 请求 | 返回业务数据 |
|---|---|---|---|---|
| POST | `MS/memories` | `AddMemories` | Body：`AddMemoriesParam` | `AddMemoriesResult` |
| GET | `MS/memories` | `ListMemories` | Query：`ListMemoriesParam` | `AgentCorePageResult<MemoryListItemResult>` |
| POST | `MS/memories/search` | `SearchMemories` | Body：`SearchMemoriesParam` | `SearchMemoriesResult` |
| GET | `MS/memories/{memoryId}` | `GetMemory` | — | `MemoryResult` |
| PUT | `MS/memories/{memoryId}` | `UpdateMemory` | Body：`UpdateMemoryParam` | `UpdateMemoryResult` |
| DELETE | `MS/memories/{memoryId}` | `DeleteMemory` | — | 无业务数据 |
| POST | `MS/memories/{memoryId}/actions/revoke` | `RevokeMemory` | — | 无业务数据 |

##### 4.13.2.3 记忆来源会话（3 项）

| 方法 | 路径 | AgentCore Action | 请求 | 返回业务数据 |
|---|---|---|---|---|
| GET | `MS/sessions` | `ListMemorySessions` | Query：`ListMemorySessionsParam` | `AgentCorePageResult<MemorySessionListItemResult>` |
| GET | `MS/messages` | `ListMemorySessionMessages` | Query：`ListMemorySessionMessagesParam` | `AgentCorePageResult<MemorySessionMessageListItemResult>` |
| DELETE | `MS/memory-sessions/{sessionId}` | `DeleteMemorySession` | Query：`DeleteMemorySessionParam` | 无业务数据 |

这些会话是 AgentCore 记忆来源，不是 Fun-AgentCore 对话代理在本地数据库中维护的对话历史。删除来源会话及其事件历史不会删除已经提取出的记忆项。

##### 4.13.2.4 提取规则（5 项）

| 方法 | 路径 | AgentCore Action | 请求 | 返回业务数据 |
|---|---|---|---|---|
| POST | `MS/memory-rules` | `CreateMemoryRule` | Body：`CreateMemoryRuleParam` | `CreateMemoryRuleResult` |
| GET | `MS/memory-rules` | `ListMemoryRules` | Query：`ListMemoryRulesParam` | `AgentCorePageResult<MemoryRuleListItemResult>` |
| GET | `MS/memory-rules/{ruleId}` | `GetMemoryRule` | — | `MemoryRuleResult` |
| PUT | `MS/memory-rules/{ruleId}` | `UpdateMemoryRule` | Body：`UpdateMemoryRuleParam` | `UpdateMemoryRuleResult` |
| DELETE | `MS/memory-rules/{ruleId}` | `DeleteMemoryRule` | — | 无业务数据 |

##### 4.13.2.5 提取任务（3 项）

| 方法 | 路径 | AgentCore Action | 请求 | 返回业务数据 |
|---|---|---|---|---|
| GET | `MS/memory-tasks` | `ListMemoryTasks` | Query：`ListMemoryTasksParam`，`ruleId` 必填 | `AgentCorePageResult<MemoryTaskListItemResult>` |
| GET | `MS/memory-tasks/{taskId}` | `GetMemoryTask` | — | `MemoryTaskResult` |
| POST | `MS/memory-tasks/{taskId}/actions/retry` | `RetryMemoryTask` | — | `RetryMemoryTaskResult` |

#### 4.13.3 请求 DTO

##### 4.13.3.1 空间配置

| DTO | 字段 | 类型 | 说明 |
|---|---|---|---|
| `ListMemoryStoresParam` | `maxResults`、`nextToken` | `Integer`、`String` | 可选分页参数 |
| `CreateMemoryStoreParam` | `memoryStoreName` | `String` | 必填，工作空间内的记忆空间名称 |
| 同上 | `description`、`extractInstructions` | `String` | 可选描述和空间级提取指令 |
| `UpdateMemoryStoreParam` | `description`、`extractInstructions` | `String` | 更新描述和空间级提取指令，未提交字段不修改 |

`clientToken` 仅作为创建、更新记忆空间的可选 Query 参数，不放入上述 JSON body。

##### 4.13.3.2 写入记忆：`AddMemoriesParam`

| 字段 | 类型 | 说明 |
|---|---|---|
| `extract` | `Boolean` | 省略或 `true` 使用提取流程；`false` 使用直接写入流程 |
| `text` | `String` | 提取模式的文本，与 `messages` 二选一 |
| `messages` | `List<Messages>` | 提取模式的消息列表；每项含 `role`、`content`、可选 `referenceTime`，均为 `String` |
| `referenceTime` | `String` | 提取模式的参考时间，RFC 3339 格式，含时区 |
| `metadata` | `Map<String,String>` | 提取模式的请求级元数据 |
| `memories` | `List<Memories>` | 直接写入模式必填，1～100 项；每项含 `text: String`、`type: String`、`metadata: Map<String,String>` |
| `scope` | `Scope` | `agentId`、`sessionId`、`teamId`、`userId`，均为 `String` |
| `sync` | `Boolean` | 是否同步等待提取完成，平台默认 `true` |

直接写入模式不混用 `text`、`messages`、`referenceTime` 或请求级 `metadata`；元数据放在各项 `memories[].metadata` 中。类型使用 `semantic`、`skill`、`user_profile`、`session_summary`；`auto` 是提取策略，不是直接写入的记忆类型。

直接写入示例：

```json
{
  "extract": false,
  "scope": {"userId": "customer-1", "teamId": "team-1"},
  "memories": [
    {"text": "偏好中文回复", "type": "user_profile", "metadata": {"source": "manual"}}
  ]
}
```

##### 4.13.3.3 查询、搜索与修改记忆

| DTO | 字段 | 类型 | 说明 |
|---|---|---|---|
| `ListMemoriesParam` | `agentId`、`sessionId`、`teamId`、`userId` | `String` | 可选作用域筛选 |
| 同上 | `source` | `String` | 来源筛选：`session_extraction`、`content_extraction`、`direct` |
| 同上 | `types` | `String` | **JSON 数组字符串**，如 `["semantic","skill"]`，按 Query 编码 |
| 同上 | `updatedAtFrom`、`updatedAtTo` | `String` | 更新时间范围，RFC 3339 格式，含时区 |
| 同上 | `valid` | `Boolean` | 有效性筛选；平台默认查询有效记忆，查询撤回项传 `false` |
| 同上 | `maxResults`、`nextToken` | `Integer`、`String` | 可选分页参数 |
| `SearchMemoriesParam` | `query` | `String` | 必填搜索文本 |
| 同上 | `scope` | `Scope` | 可选作用域，包含 `agentId`、`sessionId`、`teamId`、`userId` |
| 同上 | `types` | `List<String>` | **JSON 数组**，与 ListMemories Query 中的字符串类型不同 |
| 同上 | `metadata` | `Map<String,String>` | 可选元数据筛选 |
| 同上 | `topK` | `Integer` | 返回数量 |
| 同上 | `enableRerank` | `Boolean` | 是否重排 |
| 同上 | `minScore`、`minSimilarity` | `Float` | 分数和相似度阈值 |
| `UpdateMemoryParam` | `text` | `String` | 记忆正文 |
| 同上 | `metadata` | `Map<String,String>` | 记忆元数据 |

##### 4.13.3.4 来源会话

| DTO | 字段 | 类型 | 说明 |
|---|---|---|---|
| `ListMemorySessionsParam` | `agentId`、`teamId`、`userId` | `String` | 可选筛选 |
| 同上 | `maxResults` | `Integer` | 平台默认 100，范围 1～100 |
| 同上 | `nextToken` | `String` | 可选游标 |
| `ListMemorySessionMessagesParam` | `sessionId` | `String` | 必填 |
| 同上 | `userId`、`agentId` | `String` | 至少填写一个；该请求没有 `teamId` 字段 |
| 同上 | `maxResults` | `Integer` | 平台默认 200，范围 1～500 |
| 同上 | `nextToken` | `String` | 可选游标 |
| `DeleteMemorySessionParam` | `agentId`、`teamId`、`userId` | `String` | Query 中的作用域字段；`sessionId` 来自路径 |

##### 4.13.3.5 提取规则

| DTO | 字段 | 类型 | 说明 |
|---|---|---|---|
| `CreateMemoryRuleParam` | `name` | `String` | 必填规则名称 |
| 同上 | `description` | `String` | 可选说明 |
| 同上 | `enabled` | `Boolean` | 可选启用标记，平台默认 `true` |
| 同上 | `strategy` | `Strategy` | 必填策略；`type: String` 必填，`instruction: String` 可选 |
| `ListMemoryRulesParam` | `nameLike` | `String` | 可选名称筛选 |
| 同上 | `enabled` | `Boolean` | 可选启用状态，`false` 也作为筛选值发送 |
| 同上 | `maxResults`、`nextToken` | `Integer`、`String` | 可选分页参数 |
| `UpdateMemoryRuleParam` | `name`、`description` | `String` | 可选更新字段 |
| 同上 | `enabled` | `Boolean` | 可选更新字段，可传 `false` 禁用 |
| 同上 | `strategy` | `Strategy` | 部分更新；`type`、`instruction` 均可省略，保留对应原值；`instruction=""` 清空 |

策略类型为 `auto`、`semantic`、`skill`、`user_profile`、`session_summary`。空间级指令与规则级指令共同生效，冲突时规则级优先；`auto` 不配置非空指令。更新规则至少修改一个字段，不要求重新填写创建接口的必填字段。

##### 4.13.3.6 任务列表：`ListMemoryTasksParam`

| 字段 | 类型 | 说明 |
|---|---|---|
| `ruleId` | `String` | 必填规则 ID |
| `status` | `String` | 可选任务状态筛选，如 `FAILED`、`SUCCEEDED` |
| `maxResults` | `Integer` | 可选分页大小 |
| `nextToken` | `String` | 可选游标，保持与上一页相同的规则及筛选条件 |

#### 4.13.4 返回 DTO

以下字段由平台按操作和状态返回，可空值不强制填充。所有时间字符串保留平台格式，不转换为本地时间。

##### 4.13.4.1 记忆空间与删除结果

`CreateMemoryStoreResult`、`MemoryStoreResult`、`UpdateMemoryStoreResult`、`DeleteMemoryStoreResult` 具有相同业务字段：

| 字段 | 类型 | 说明 |
|---|---|---|
| `memoryStoreId`、`memoryStoreName`、`workspaceId` | `String` | 资源 ID、名称及工作空间 ID |
| `description`、`extractInstructions` | `String` | 描述和空间级提取指令 |
| `status` | `String` | 平台资源状态，例如 `Creating`、`Ready`、`CreateFailed`、`Deleting`、`DeleteFailed` |
| `createdAt`、`updatedAt` | `String` | 创建及更新时间 |
| `memoryCount`、`eventCount` | `Long` | 记忆项及事件数量 |

`MemoryStoreListItemResult` 包含上述字段中的全部字符串字段，不含 `memoryCount`、`eventCount`。列表不会为了补计数逐项调用详情。

删除空间返回 `DeleteMemoryStoreResult`。调用方按 `status` 判断删除进度，HTTP 成功不表示资源已物理删除。上游删除调用成功返回后，Fun-AgentCore 移除本地资源归属及授权。

##### 4.13.4.2 写入、查询和搜索结果

| DTO | 字段与类型 |
|---|---|
| `AddMemoriesResult` | `memories: List<{memoryId: String}>`、`taskId: String`、`taskIds: List<String>`；保留单任务字段，同时透出多规则提取的任务 ID 列表 |
| `MemoryListItemResult`、`MemoryResult`、`UpdateMemoryResult` | `memoryId: String`、`content: {text: String}`、`metadata: Map<String,String>`、`scope: {agentId,sessionId,teamId,userId}`（均为 String）、`source: String`、`type: String`、`valid: Boolean`、`createdAt: String`、`updatedAt: String` |
| `SearchMemoriesResult` | `memories: List<{memory,score,similarity}>`；每项 `memory` 包含上述记忆字段，`score` 和 `similarity` 为 `Float` |

撤回操作保留内容并将记忆设为无效；物理删除使用 DeleteMemory。AddMemories 异步返回的任务 ID 可通过 GetMemoryTask 查询提取进度，不能用“请求成功”代替提取成功。

##### 4.13.4.3 来源会话及消息

| DTO | 字段与类型 |
|---|---|
| `MemorySessionListItemResult` | `agentId`、`sessionId`、`teamId`、`userId`、`title`、`createdAt` 为 `String`；`metadata: Map<String,String>`。作用域字段平铺，不放入 `scope` |
| `MemorySessionMessageListItemResult` | `role: String`、`content: String` |

##### 4.13.4.4 规则与统计

`CreateMemoryRuleResult`、`MemoryRuleListItemResult`、`UpdateMemoryRuleResult` 的字段：

- `ruleId`、`memoryStoreId`、`name`、`description`、`createdAt`、`updatedAt`：`String`。
- `enabled`：`Boolean`。
- `strategy`：`{type: String, instruction: String}`。

`MemoryRuleResult` 在这些字段之外增加：

- `taskCount`、`succeededTaskCount`、`failedTaskCount`：`Long`。
- `lastExecutedAt`、`lastTaskId`、`lastTaskStatus`：`String`。

`taskCount` 统计已经开始执行的不同任务 ID，重试同一任务不重复计数。

##### 4.13.4.5 任务、输入与重试

`MemoryTaskListItemResult` 字段：

| 字段 | 类型 |
|---|---|
| `taskId`、`status`、`triggerType`、`createdAt`、`startedAt`、`finishedAt` | `String` |
| `inputMessageCount`、`inputTokenCount` | `Long` |
| `strategyConfig` | `{type: String, instruction: String}` |
| `memories` | `List<{memoryId: String}>` |
| `changes` | `List<{memoryId: String, operation: String}>` |
| `error` | `{code: String, message: String}` |

`MemoryTaskResult` 包含这些字段，并增加 `input`，用于查询单个任务的输入：

| 路径（相对于 input） | 类型／结构 |
|---|---|
| `type`、`text`、`referenceTime` | `String` |
| `metadata` | `Map<String,String>` |
| `messages` | `List<{role: String, content: String, referenceTime: String}>` |
| `events` | 事件数组，每项包含 `eventId: String`、`timestamp: Long`、`type: String`、`data: InputEventsData`（下述固定字段） |
| `events[].data` | `role`、`callId`、`summary`、`parentEventId` 为 `String`；`eventIds: List<String>`；另含 `parentScope`、`content` |
| `events[].data.parentScope` | `{agentId: String, sessionId: String, teamId: String, userId: String}` |
| `events[].data.content` | 数组；每项的 `callId`、`format`、`name`、`text`、`type` 为 `String`，`arguments`、`value` 为平台定义的任意 JSON 值 |

除 `arguments` 和 `value` 这两个 SDK 定义的任意 JSON 字段外，上述嵌套结构均使用 Fun-AgentCore 自有具体 DTO。

`RetryMemoryTaskResult` 包含 `taskId: String`、`status: String`。重试使用原任务 ID、原输入和策略快照，不创建一份新输入；仅对平台允许重试的失败任务调用，失败原因读取原始错误。

#### 4.13.5 调用顺序与 MCP

1. 创建记忆空间，使用 GetMemoryStore 确认可用状态。
2. 按需要创建、启用提取规则；直接写入则调用 AddMemories 并设置 `extract=false`。
3. 提取流程使用 `text` 或 `messages`。读取 `taskId`／`taskIds`，按任务状态判断完成与失败。
4. 使用 ListMemories／SearchMemories 读取结果，使用规则详情和任务详情查看执行统计及原始错误。
5. 撤回用 RevokeMemory；删除记忆项、来源会话、规则、空间分别使用各自 Delete 接口。

记忆 MCP 使用独立的 `POST MS/mcp?clientToken=...` 官方市场模板安装接口，返回 `InstallMcpMarketItemResult`；MCP 详情和关闭使用工具 API。上述 23 项为记忆资源接口，MCP 安装和 Agent 绑定通过各自接口操作。来源会话、规则、任务管理和撤回能力由后端 API 提供。

### 4.14 Agent 调用端点（后端保留）（3 项）

实现：`DeveloperAgentCoreServiceEndpointController`。

提供 AgentCore ServiceEndpoint 的 List/Get/GetApiKey。当前没有 ServiceEndpoint 创建/修改/删除、AgentVersion 管理或弹性策略 API。端点 API Key 与 Fun-AgentCore 管理员 API Key 分开；普通用户页面不展示端点 API Key。

| 方法 | 完整路径 | 用途 | 入参（不重复列路径参数） | 返回业务数据 |
|---|---|---|---|---|
| GET | `/api/developer/workspaces/{workspaceId}/service-endpoints` | 查询 ServiceEndpoint | Query：`ListServiceEndpointsParam` | `AgentCorePageResult<ServiceEndpointListItemResult>` |
| GET | `/api/developer/workspaces/{workspaceId}/service-endpoints/{serviceEndpointId}` | 查询 ServiceEndpoint 详情 | — | `ServiceEndpointResult` |
| POST | `/api/developer/workspaces/{workspaceId}/service-endpoints/{serviceEndpointId}/api-key/get` | 获取 ServiceEndpoint API Key | — | `ServiceEndpointApiKeyResult` |

### 4.15 Agent 高级预配置（1 项）

实现：`DeveloperAgentCoreAgentSettingsController`。

读取 Fun-AgentCore 管理员按工作空间和 Agent 类型保存的预配置，不是 AgentCore 的独立“设置资源”。`agentType` 只支持 `ManagedAgent`、`CustomAgent`；`ExternalAgent` 会被拒绝。

| 方法 | 完整路径 | 用途 | 入参（不重复列路径参数） | 返回业务数据 |
|---|---|---|---|---|
| GET | `/api/developer/workspaces/{workspaceId}/agent-settings` | 获取 Agent 高级配置选项 | Query：`agentType`（必填：`ManagedAgent` / `CustomAgent`） | `AgentAdvancedSettingsResult` |

### 4.16 容器镜像选择辅助（3 项）

实现：`DeveloperAgentCoreAcrController`。

由 `AcrListService` 通过官方 OpenAPI SDK `cr20181201:2.2.4` 查询企业版 ACR，不是 AgentCore OpenAPI。仓库和镜像版本接口保留 `instanceType` 参数，默认值为 `enterprise`，不支持个人版。

查询仓库必须提供 `instanceId`；查询镜像版本必须提供 `instanceId + repoId`。`repoNamespace`、`repoName` 保留为可选参数，不参与企业版查询。

| 方法 | 完整路径 | 用途 | 入参（不重复列路径参数） | 返回业务数据 |
|---|---|---|---|---|
| GET | `/api/developer/workspaces/{workspaceId}/acr/instances` | 列出企业版 ACR 实例 | — | `List<AcrInstanceResult>` |
| GET | `/api/developer/workspaces/{workspaceId}/acr/repositories` | 列出镜像仓库 | Query：`instanceType`（默认 `enterprise`，仅支持企业版）<br>Query：`instanceId`（企业版必填） | `List<AcrRepositoryResult>` |
| GET | `/api/developer/workspaces/{workspaceId}/acr/tags` | 列出仓库镜像版本 | Query：`instanceType`（默认 `enterprise`，仅支持企业版）<br>Query：`instanceId`、`repoId`（企业版均必填）<br>Query：`repoNamespace`、`repoName`（保留参数，不使用） | `List<AcrImageTagResult>` |

### 4.17 Agent 代码包辅助（后端保留）（2 项）

实现：`DeveloperAgentCoreCodePackageController`。

提供 AgentCore `GetAgentCodePackageUploadUrl`、`ValidateAgentCodePackageFromOss`。普通用户前端采用自定义镜像方式，代码包能力通过后端 API 提供。

| 方法 | 完整路径 | 用途 | 入参（不重复列路径参数） | 返回业务数据 |
|---|---|---|---|---|
| POST | `/api/developer/workspaces/{workspaceId}/agent-code-packages/upload-url` | 获取 Agent 代码包上传地址 | Body：`GetAgentCodePackageUploadUrlParam` | `AgentCodePackageUploadUrlResult` |
| POST | `/api/developer/workspaces/{workspaceId}/agent-code-packages/validate-from-oss` | 校验 Agent 代码包 | Body：`ValidateAgentCodePackageFromOssParam` | `ValidateAgentCodePackageFromOssResult` |

### 4.18 调用代理与会话历史（5 项）

实现：`DeveloperAgentCoreConversationController`。

Fun-AgentCore 提供 AG-UI 调用代理，并在本地存储会话和消息。历史按当前用户和工作空间隔离，前端通过 Fun-AgentCore 代理进行流式对话。

`AgentChatParam` 包含必填 `agentId`、`runId`、`messages`，可选 `promptVariables`；`sessionId` 由调用方提供，首次有效调用时创建本地会话。提示词变量透传至 AG-UI `forwardedProps.system_prompt_vars`。当前没有独立创建、重命名或删除会话的 HTTP 接口。

| 方法 | 完整路径 | 用途 | 入参（不重复列路径参数） | 返回业务数据 |
|---|---|---|---|---|
| GET | `/api/developer/workspaces/{workspaceId}/llm-sessions/agents` | 查询有会话历史的 Agent | Query：`pageNumber`（默认 `1`）<br>Query：`pageSize`（默认 `20`） | `AgentSessionSummaryPageResult` |
| GET | `/api/developer/workspaces/{workspaceId}/llm-sessions` | 查询 Agent 会话历史 | Query：`agentId`（必填）<br>Query：`pageNumber`（默认 `1`）<br>Query：`pageSize`（默认 `20`） | `LlmSessionPageResult` |
| GET | `/api/developer/workspaces/{workspaceId}/llm-sessions/{sessionId}` | 查询会话详情 | — | `LlmSessionResult` |
| POST | `/api/developer/workspaces/{workspaceId}/llm-sessions/{sessionId}/chat` | 通过 Fun-AgentCore 代理 AG-UI 流式对话 | Body：`AgentChatParam` | SSE：`text/event-stream`，响应头 运行标识头（名称见 `DeveloperAgentCoreConversationController`） |
| POST | `/api/developer/workspaces/{workspaceId}/llm-sessions/{sessionId}/runs/{runId}/stop` | 停止当前 AG-UI Run | — | 无业务数据 |

### 4.19 原生知识库、资产、分片和检索（18 项）

实现：`DeveloperAgentCoreKnowledgeBaseController`。请求字段、响应字段及完整上传流程见[本节详细说明](#knowledge-base-api-details)。

这组接口操作 AgentCore 原生知识库，与第 4.10 节的知识库连接视图分开。资源类型为 `KnowledgeBase`，授权字段为 `selectedResources.knowledgeBaseIds`；创建占用户在当前工作空间的知识库创建额度。文档、分片、检索和来源操作沿用所属知识库权限，不单独授权或计入创建额度。先创建知识库，再上传文件或配置来源。用户页面通过 Fun-AgentCore 后端上传；CLI 和 API 调用方也可使用申请地址、直传文件、确认上传这三个接口。

| 方法 | 完整路径 | 用途 | 入参（不重复列路径参数） | 返回业务数据 |
|---|---|---|---|---|
| POST | `/api/developer/workspaces/{workspaceId}/knowledge-bases` | 创建知识库 | Body: `CreateKnowledgeBaseParam`<br>Query：`clientToken`（可选） | `KnowledgeBaseResult` |
| GET | `/api/developer/workspaces/{workspaceId}/knowledge-bases` | 查询知识库列表 | Query: `ListKnowledgeBasesParam` | `AgentCorePageResult<KnowledgeBaseResult>` |
| GET | `/api/developer/workspaces/{workspaceId}/knowledge-bases/{knowledgeBaseId}` | 查询知识库 | — | `KnowledgeBaseResult` |
| PATCH | `/api/developer/workspaces/{workspaceId}/knowledge-bases/{knowledgeBaseId}` | 更新知识库 | Body: `UpdateKnowledgeBaseParam`<br>Query：`clientToken`（可选） | `KnowledgeBaseResult` |
| DELETE | `/api/developer/workspaces/{workspaceId}/knowledge-bases/{knowledgeBaseId}` | 删除知识库 | — | `KnowledgeBaseResult` |
| POST | `/api/developer/workspaces/{workspaceId}/knowledge-bases/{knowledgeBaseId}/assets/upload` | 经 Fun-AgentCore 上传文件并提交处理 | Query：`clientToken`（必填）；multipart：`file`（文件）、`params`（application/json，`BeginAssetUploadParam`） | `AssetResult` |
| POST | `/api/developer/workspaces/{workspaceId}/knowledge-bases/{knowledgeBaseId}/assets/begin-upload` | 申请知识库资产上传地址 | Body: `BeginAssetUploadParam`<br>Query：`clientToken`（可选） | `BeginAssetUploadResult` |
| POST | `/api/developer/workspaces/{workspaceId}/knowledge-bases/{knowledgeBaseId}/assets/{assetId}/complete-upload` | 确认知识库资产上传 | Body: `CompleteAssetUploadParam` | `AssetResult` |
| GET | `/api/developer/workspaces/{workspaceId}/knowledge-bases/{knowledgeBaseId}/assets` | 查询知识库资产列表 | Query: `ListAssetsParam` | `AgentCorePageResult<AssetResult>` |
| GET | `/api/developer/workspaces/{workspaceId}/knowledge-bases/{knowledgeBaseId}/assets/{assetId}` | 查询知识库资产 | — | `AssetResult` |
| PATCH | `/api/developer/workspaces/{workspaceId}/knowledge-bases/{knowledgeBaseId}/assets/{assetId}` | 更新知识库资产 | Body: `UpdateAssetParam` | `AssetResult` |
| DELETE | `/api/developer/workspaces/{workspaceId}/knowledge-bases/{knowledgeBaseId}/assets/{assetId}` | 删除知识库资产 | — | `AssetResult` |
| GET | `/api/developer/workspaces/{workspaceId}/knowledge-bases/{knowledgeBaseId}/assets/{assetId}/download-url` | 获取知识库资产下载地址 | — | `AssetDownloadUrlResult` |
| GET | `/api/developer/workspaces/{workspaceId}/knowledge-bases/{knowledgeBaseId}/chunks` | 查询 Chunk 列表 | Query: `ListChunksParam` | `AgentCorePageResult<ChunkResult>` |
| GET | `/api/developer/workspaces/{workspaceId}/knowledge-bases/{knowledgeBaseId}/assets/{assetId}/chunks/{chunkSeq}` | 查询 Chunk | — | `ChunkResult` |
| PATCH | `/api/developer/workspaces/{workspaceId}/knowledge-bases/{knowledgeBaseId}/assets/{assetId}/chunks/{chunkSeq}` | 更新 Chunk | Body: `UpdateChunkParam`<br>Query：`clientToken`（修改 content 时必填，仅修改 enabled 时可省略） | `UpdateChunksResult` |
| PATCH | `/api/developer/workspaces/{workspaceId}/knowledge-bases/{knowledgeBaseId}/assets/{assetId}/chunks` | 批量启停 Chunk | Body: `UpdateChunksParam` | `UpdateChunksResult` |
| POST | `/api/developer/workspaces/{workspaceId}/knowledge-bases/{knowledgeBaseId}/search` | 检索知识库 | Body: `SearchKnowledgeBaseParam` | `SearchKnowledgeBaseResult` |

<a id="knowledge-base-api-details"></a>

原生知识库、内容、来源和管理员目录共 26 项：17 项知识库及内容 API、1 项 Fun-AgentCore 文件上传 API、7 项 OSS/飞书来源 API、1 项管理员目录 API。CLI 通过 `knowledge-base` 命令组和管理员目录命令提供其中 25 项接口，文件上传采用申请地址、直传、确认三步；管理端目录使用 `admin knowledge-base list <workspaceId>`。用户页面同时提供知识库和知识库连接，知识库详情包含文档、分片、外部来源和召回测试。命令说明见 [CLI README](CLI.md)。

#### 4.19.1 路径、鉴权和资源模型

- 用户接口前缀：`/api/developer/workspaces/{workspaceId}/knowledge-bases`，以下记作 `N`。需 Fun-AgentCore 用户登录。
- 管理员目录：`GET /api/manage/resources/workspaces/{workspaceId}/knowledge-bases`，需管理员身份，查询参数及结果与 ListKnowledgeBases 相同，不做用户资源过滤。
- 知识库使用 AgentCore `knowledgeBaseId`；资产使用 `assetId`；分片使用 `assetId + chunkSeq`。路径已确定资源范围，无需再传知识库名称。创建时的 `name` 是名称字段，不是路径标识。
- 用户须有工作空间权限及目标知识库权限。`ALL` 可访问该空间的所有知识库，`SELECTED` 按 `knowledgeBaseIds` 过滤；文档、分片、检索和来源操作均检查父知识库权限。
- 授权和配额使用用户、用户组及系统默认配额 API，资源类型为 `KnowledgeBase`。只统计本用户在该工作空间创建的知识库，管理员分配的知识库不计入；文档和分片不单独占创建额度。默认额度为 0，由管理员设置。
- `knowledge-base-connections` 是独立的 MCP 知识库连接视图，按 `Mcp` 授权和计额；本章接口管理原生知识库，不创建 MCP 连接或自动绑定 Agent。

除专用文件上传接口使用 multipart 外，请求体为原始 JSON 对象，不加 `body`、`data` 包装。响应使用第 1.2 节的统一信封，下面所有返回类型均指信封中的 `data`。下游错误码、错误消息、HTTP 状态和 RequestId 保留到 Fun-AgentCore 响应；SDK 未获得上游 HTTP 响应时返回 500，保留 SDK 原始错误码和消息。来源 API 的 HTTP 200 业务失败也返回 `successResponse=false`。

所有请求和结果均为 Fun-AgentCore 自有 DTO。17 项 AgentCore API 调用官方 Java SDK `agentcore20260804:3.10.0` 的对应知识库方法；7 项来源 API 调用官方 OpenAPI SDK `eventbridge20200401:7.7.2` 的对应方法。二者沿用管理员配置的 AK/SK、可选 STS Token 和地域。知识库 SDK 实现位于 `AgentCoreKnowledgeBaseApi` 边界之后，Controller、DTO、授权和配额保持独立。

Fun-AgentCore 接受原始 JSON 请求；调用 AgentCore 时由 SDK 编码参数。对于知识库描述，Fun-AgentCore 仍接受显式 `null` 表示清空，调用层将其转换为 SDK 约定的空字符串；未提交描述字段时不修改。

#### 4.19.2 知识库 SDK 操作对应（17 项）

所有 ID 路径参数均必填；`chunkSeq` 从 1 开始。`clientToken` 用于表中列出的四个接口，作为 Query 传递，不放在 JSON body 中。CreateKnowledgeBase、UpdateKnowledgeBase、BeginAssetUpload 可省略；UpdateChunk 修改 `content` 时必填，仅修改 `enabled` 时可省略。

| 方法 | 路径 | AgentCore Action | 请求 DTO | 返回业务数据 |
|---|---|---|---|---|
| POST | `N` | `CreateKnowledgeBase` | Body：`CreateKnowledgeBaseParam`；Query：`clientToken`（可选） | `KnowledgeBaseResult` |
| GET | `N` | `ListKnowledgeBases` | Query：`ListKnowledgeBasesParam` | `AgentCorePageResult<KnowledgeBaseResult>` |
| GET | `N/{knowledgeBaseId}` | `GetKnowledgeBase` | — | `KnowledgeBaseResult` |
| PATCH | `N/{knowledgeBaseId}` | `UpdateKnowledgeBase` | Body：`UpdateKnowledgeBaseParam`；Query：`clientToken`（可选） | `KnowledgeBaseResult` |
| DELETE | `N/{knowledgeBaseId}` | `DeleteKnowledgeBase` | — | `KnowledgeBaseResult` |
| POST | `N/{knowledgeBaseId}/assets/begin-upload` | `BeginAssetUpload` | Body：`BeginAssetUploadParam`；Query：`clientToken`（可选） | `BeginAssetUploadResult` |
| POST | `N/{knowledgeBaseId}/assets/{assetId}/complete-upload` | `CompleteAssetUpload` | Body：`CompleteAssetUploadParam` | `AssetResult` |
| GET | `N/{knowledgeBaseId}/assets` | `ListAssets` | Query：`ListAssetsParam` | `AgentCorePageResult<AssetResult>` |
| GET | `N/{knowledgeBaseId}/assets/{assetId}` | `GetAsset` | — | `AssetResult` |
| PATCH | `N/{knowledgeBaseId}/assets/{assetId}` | `UpdateAsset` | Body：`UpdateAssetParam` | `AssetResult` |
| DELETE | `N/{knowledgeBaseId}/assets/{assetId}` | `DeleteAsset` | — | `AssetResult` |
| GET | `N/{knowledgeBaseId}/assets/{assetId}/download-url` | `GetAssetDownloadUrl` | — | `AssetDownloadUrlResult` |
| GET | `N/{knowledgeBaseId}/chunks` | `ListChunks` | Query：`ListChunksParam` | `AgentCorePageResult<ChunkResult>` |
| GET | `N/{knowledgeBaseId}/assets/{assetId}/chunks/{chunkSeq}` | `GetChunk` | — | `ChunkResult` |
| PATCH | `N/{knowledgeBaseId}/assets/{assetId}/chunks/{chunkSeq}` | `UpdateChunk` | Body：`UpdateChunkParam`；Query：`clientToken`（修改 content 时必填） | `UpdateChunksResult` |
| PATCH | `N/{knowledgeBaseId}/assets/{assetId}/chunks` | `UpdateChunks` | Body：`UpdateChunksParam` | `UpdateChunksResult` |
| POST | `N/{knowledgeBaseId}/search` | `SearchKnowledgeBase` | Body：`SearchKnowledgeBaseParam` | `SearchKnowledgeBaseResult` |

##### 4.19.2.1 列表和异步状态

原生列表统一返回 `items`、`maxResults`、`nextToken`、`totalCount`。`maxResults` 取值 0～100，省略或传 0 时上游按 20 查询。SELECTED 下知识库列表会过滤当前页并省略 `totalCount`，保留 `nextToken`；空页不代表结束，应继续到游标为空。资产和分片列表已由父知识库授权限定范围。

创建、删除、上传处理及分片更新可能异步完成。成功受理不等于处理完成：调用对应 Get/List 查看 `status`、`lastError`，并按返回状态决定下一步。删除知识库成功受理后，Fun-AgentCore 清除本地归属和资源授权。

##### 4.19.2.2 文件上传

###### 4.19.2.2.1 用户页面：经 Fun-AgentCore 后端上传

`POST N/{knowledgeBaseId}/assets/upload?clientToken={token}`，需用户登录及父知识库权限，返回 `AssetResult`，响应设置 `Cache-Control: no-store`。

| 参数 | 位置／类型 | 必填 | 说明 |
|---|---|---|---|
| `clientToken` | Query / String | 是 | 同一次上传重试使用相同值，修改上传参数或重新选择文件时使用新值 |
| `file` | multipart / binary | 是 | 原始文件，单文件不超过 50MB |
| `params` | multipart / application/json | 是 | 复用 `BeginAssetUploadParam`；`fileName` 必填，可传 `assetId`、`overwrite`、`metadata`、`chunkConfiguration` 等已有字段 |

浏览器将文件交给 Fun-AgentCore，后端通过 AgentCore SDK 申请上传地址，使用返回的签名请求头将文件流 PUT 至返回地址，再通过 SDK 确认上传。上传目标与请求头均由 AgentCore 返回，调用方不传上传 URL。前端省略浏览器推测的 MIME 类型，由 AgentCore 根据文件名推导，再按签名请求头上传。

返回 `PENDING`／`PROCESSING` 表示已提交处理，通过 GetAsset／ListAssets 查询后续状态；返回 `FAILED` 时读取原始 `lastError`。幂等重放返回处理中或终态时不会重新 PUT；文件已上传但确认失败时，重试保留原会话，OSS 返回 `409 FileAlreadyExists` 后继续由 CompleteAssetUpload 校验已有原件，不覆盖该原件。其他 OSS 错误保留原始响应体、错误码、HTTP 状态及 `x-oss-request-id`。

该接口只负责已有知识库的单文件上传，不创建知识库或来源，不单独计算创建配额。请求总大小上限为 52MB，用于容纳 50MB 文件及 multipart 参数；部署代理也需设置相应大小与超时限制。

###### 4.19.2.2.2 CLI／API 调用方：标准三步上传

1. 创建知识库并查询至可用。
2. `POST N/{knowledgeBaseId}/assets/begin-upload`，至少提交 `fileName`，记录 `assetId`、`uploadId`、`status`。
3. 返回有效 `uploadUrl` 时，对该地址 PUT 文件原始字节，原样携带返回的 `headers`。
4. `POST N/{knowledgeBaseId}/assets/{assetId}/complete-upload`，提交 `{"uploadId":"..."}`。
5. 查询资产处理状态及 `lastError`，完成后查看分片、检索或下载。

Begin 在幂等重放或来源版本去重时可能返回已有处理状态而不返回上传地址，应遵循返回状态，不能无条件再次 PUT。`sourceUri` 只记录原件出处，不读取该 URI 并自动导入；OSS 来源使用[第 4.20 节 API](#knowledge-base-source-api-details)。浏览器页面使用上面的 Fun-AgentCore 上传接口，避免依赖平台托管 OSS 的浏览器跨域配置。

Begin 和下载地址响应设置 `Cache-Control: no-store`。`metadataSchema` 在创建知识库时声明，资产 metadata 的 value 为字符串。Embedding 模型、维度和元数据 schema 创建后不可修改。

##### 4.19.2.3 分片更新与检索

Get/List 返回 `chunkToken`，修改时原样带回；版本冲突应重新查询最新分片。单片更新可修改 `content` 或 `enabled`；修改正文时还须提供 Query `clientToken`，按上游语义进行幂等重试。批量更新只修改启用状态，按每项返回结果和 `failedCount` 判断，HTTP 成功不等于每片修改成功。

`SearchKnowledgeBase` 提供 KEYWORD、VECTOR、HYBRID 检索及可选重排，返回检索命中的分片。Agent 对话通过独立的对话接口调用。

#### 4.19.3 原生请求 DTO 字段

表中“必填”指该对象存在时字段是否必填；嵌套父对象可选时不会要求无条件提交其子字段。未声明的可选值保持省略，由 AgentCore 应用默认值与业务校验。

##### 4.19.3.1 `CreateKnowledgeBaseParam`

| 字段 | 类型 | 必填 | 说明 |
|---|---|---|---|
| `name` | `String` | 是 | 工作空间内的知识库名称。；最长字符数 127 |
| `description` | `String` | 否 | 知识库描述。；最长字符数 255 |
| `metadataSchema` | `List<Object>` | 否 | 声明资产可使用的元数据字段，创建后不可修改；省略表示不使用用户元数据。 |
| `metadataSchema[].name` | `String` | 是 | 工作空间内知识库的元数据字段名；同一 schema 中唯一，不得占用系统控制字段。；最长字符数 64 |
| `metadataSchema[].type` | `String` | 是 | STRING、LONG、DOUBLE、BOOLEAN 或 DATETIME。上传和更新的字符串 value 由后端按此类型解析；不接受嵌套对象。；枚举：STRING, LONG, DOUBLE, BOOLEAN, DATETIME |
| `metadataSchema[].valueMode` | `String` | 是 | CONSTANT 表示常量：value 非空时使用固定值，未配置值时由上传赋值；SYSTEM_VARIABLE 表示由系统生成，客户不得覆盖。schema 创建后不可修改。；枚举：CONSTANT, SYSTEM_VARIABLE |
| `metadataSchema[].value` | `String` | 否 | 固定值或系统变量名。沿用 DOCUMENT_NAME、FILE_TYPE、FILE_SIZE、DOCUMENT_UPLOAD_TIME、SOURCE_TYPE、SOURCE_URI、SOURCE_MODIFIED_TIME；DOCUMENT_* 在本接口中指资产原件，变量名保留 EB 兼容性。；最长字符数 255 |
| `embeddingModel` | `String` | 否 | 仅支持列出的百炼通义系模型；省略时默认 text-embedding-v4。创建后不可修改，更换模型须重建知识库。；枚举：text-embedding-v3, text-embedding-v4, qwen3.7-text-embedding, qwen3.7-text-embedding-flash |
| `embeddingDimension` | `Integer` | 否 | 省略时使用模型默认维度 1024。text-embedding-v3 支持 64、128、256、512、768、1024；text-embedding-v4 支持 64、128、256、512、768、1024、1536、2048；qwen3.7-text-embedding 支持 256、512、768、1024、1536、2048、2560；qwen3.7-text-embedding-flash 支持 256、512、768、1024。创建后不可修改。 |
| `chunkConfiguration` | `Object` | 否 | 已解析默认值的有效配置，仅影响后续新上传或显式重新处理的资产。 |
| `chunkConfiguration.strategy` | `String` | 是 | 创建和更新配置接受 AUTO（自动分块）和 BY_SEPARATOR（按分隔符分块）；响应还可包含 BY_LENGTH 和 BY_HEADING。；枚举：AUTO, BY_LENGTH, BY_SEPARATOR, BY_HEADING |
| `chunkConfiguration.separator` | `String` | 否 | BY_SEPARATOR 下必填且非空，按字面字符串整体匹配，不使用正则；其他策略忽略。；最长字符数 32 |
| `chunkConfiguration.maxChunkSize` | `Integer` | 否 | 1 至 6000 字符，沿用 EB 的字符长度口径，不是 Token 数；省略使用服务端默认值。；最小值 1；最大值 6000 |
| `chunkConfiguration.preprocessRules` | `Object` | 否 | 切分前的文本预处理规则。 |
| `chunkConfiguration.preprocessRules.replaceConsecutiveWhitespace` | `Boolean` | 否 | 是否将连续空格、换行、制表符替换为单个空格。 |
| `chunkConfiguration.preprocessRules.removeUrlsAndEmails` | `Boolean` | 否 | 是否在解析时删除 URL 和邮箱地址。 |
| `chunkConfiguration.overlapSize` | `Integer` | 否 | 仅 BY_LENGTH 生效，单位为字符，缺省为 0；有效值须大于等于 0 且小于有效 maxChunkSize，重叠后仍不超过最大分块长度。其他策略忽略，由后端按策略校验。 |
| `chunkConfiguration.headingLevel` | `Integer` | 否 | BY_HEADING 下必填且范围为 1 至 6。小于等于此级数的标题均作为边界；更深标题保留在正文，超长节按段落或句子回退，无标题文档退化为智能切分。其他策略忽略，由后端按策略校验。 |
| `searchConfiguration` | `Object` | 否 | 知识库级默认检索配置，检索请求未传对应参数时生效，可通过 UpdateKnowledgeBase 修改。 |
| `searchConfiguration.mode` | `String` | 否 | KEYWORD 为关键词检索，VECTOR 为向量检索，HYBRID 为混合检索。请求优先于知识库配置，均未配置时使用 HYBRID。；枚举：KEYWORD, VECTOR, HYBRID |
| `searchConfiguration.topK` | `Integer` | 否 | 最多返回 100 条。请求优先于知识库配置，均未配置时使用 10；权限和发布版本过滤后可能不足该数量。；最小值 1；最大值 100 |
| `searchConfiguration.rankAlgorithm` | `String` | 否 | RRF 为倒数排名融合，WEIGHTED 为加权归一融合。仅 HYBRID 生效，系统默认 RRF。；枚举：RRF, WEIGHTED |
| `searchConfiguration.rrfK` | `Integer` | 否 | RRF 的 k 参数，系统默认 60，必须大于 0。；最小值 1 |
| `searchConfiguration.vectorWeight` | `Double` | 否 | WEIGHTED 的向量路权重，系统默认 0.7，关键词路权重为 1 减去此值。；最小值 0；最大值 1 |
| `searchConfiguration.rerankEnabled` | `Boolean` | 否 | 适用于三种检索模式；请求显式指定时覆盖本配置，均未配置时为 false。 |
| `searchConfiguration.rerankModel` | `String` | 否 | 支持 qwen3-rerank、qwen3.7-text-rerank、gte-rerank-v2、qwen3-vl-rerank；请求优先于本配置，均未配置时使用 qwen3-rerank。；枚举：qwen3-rerank, qwen3.7-text-rerank, gte-rerank-v2, qwen3-vl-rerank |

##### 4.19.3.2 `ListKnowledgeBasesParam`

| 字段 | 类型 | 必填 | 说明 |
|---|---|---|---|
| `maxResults` | `Integer` | 否 | 未传或传 0 时使用默认值 20，取值范围为 0～100。；最小值 0；最大值 100 |
| `nextToken` | `String` | 否 | 首次查询不传；后续传入上一次响应中的 nextToken。 |

##### 4.19.3.3 `UpdateKnowledgeBaseParam`

| 字段 | 类型 | 必填 | 说明 |
|---|---|---|---|
| `name` | `String` | 否 | 更新后的知识库名称。；最长字符数 127 |
| `description` | `String`，可为 null | 否 | 更新后的知识库描述；省略表示不修改，显式 null 表示清空；最长字符数 255 |
| `chunkConfiguration` | `Object` | 否 | 已解析默认值的有效配置，仅影响后续新上传或显式重新处理的资产。 |
| `chunkConfiguration.strategy` | `String` | 是 | 创建和更新配置接受 AUTO（自动分块）和 BY_SEPARATOR（按分隔符分块）；响应还可包含 BY_LENGTH 和 BY_HEADING。；枚举：AUTO, BY_LENGTH, BY_SEPARATOR, BY_HEADING |
| `chunkConfiguration.separator` | `String` | 否 | BY_SEPARATOR 下必填且非空，按字面字符串整体匹配，不使用正则；其他策略忽略。；最长字符数 32 |
| `chunkConfiguration.maxChunkSize` | `Integer` | 否 | 1 至 6000 字符，沿用 EB 的字符长度口径，不是 Token 数；省略使用服务端默认值。；最小值 1；最大值 6000 |
| `chunkConfiguration.preprocessRules` | `Object` | 否 | 切分前的文本预处理规则。 |
| `chunkConfiguration.preprocessRules.replaceConsecutiveWhitespace` | `Boolean` | 否 | 是否将连续空格、换行、制表符替换为单个空格。 |
| `chunkConfiguration.preprocessRules.removeUrlsAndEmails` | `Boolean` | 否 | 是否在解析时删除 URL 和邮箱地址。 |
| `chunkConfiguration.overlapSize` | `Integer` | 否 | 仅 BY_LENGTH 生效，单位为字符，缺省为 0；有效值须大于等于 0 且小于有效 maxChunkSize，重叠后仍不超过最大分块长度。其他策略忽略，由后端按策略校验。 |
| `chunkConfiguration.headingLevel` | `Integer` | 否 | BY_HEADING 下必填且范围为 1 至 6。小于等于此级数的标题均作为边界；更深标题保留在正文，超长节按段落或句子回退，无标题文档退化为智能切分。其他策略忽略，由后端按策略校验。 |
| `searchConfiguration` | `Object` | 否 | 更新知识库级默认检索配置，立即对后续检索请求生效；省略表示不修改。 |
| `searchConfiguration.mode` | `String` | 否 | KEYWORD 为关键词检索，VECTOR 为向量检索，HYBRID 为混合检索。请求优先于知识库配置，均未配置时使用 HYBRID。；枚举：KEYWORD, VECTOR, HYBRID |
| `searchConfiguration.topK` | `Integer` | 否 | 最多返回 100 条。请求优先于知识库配置，均未配置时使用 10；权限和发布版本过滤后可能不足该数量。；最小值 1；最大值 100 |
| `searchConfiguration.rankAlgorithm` | `String` | 否 | RRF 为倒数排名融合，WEIGHTED 为加权归一融合。仅 HYBRID 生效，系统默认 RRF。；枚举：RRF, WEIGHTED |
| `searchConfiguration.rrfK` | `Integer` | 否 | RRF 的 k 参数，系统默认 60，必须大于 0。；最小值 1 |
| `searchConfiguration.vectorWeight` | `Double` | 否 | WEIGHTED 的向量路权重，系统默认 0.7，关键词路权重为 1 减去此值。；最小值 0；最大值 1 |
| `searchConfiguration.rerankEnabled` | `Boolean` | 否 | 适用于三种检索模式；请求显式指定时覆盖本配置，均未配置时为 false。 |
| `searchConfiguration.rerankModel` | `String` | 否 | 支持 qwen3-rerank、qwen3.7-text-rerank、gte-rerank-v2、qwen3-vl-rerank；请求优先于本配置，均未配置时使用 qwen3-rerank。；枚举：qwen3-rerank, qwen3.7-text-rerank, gte-rerank-v2, qwen3-vl-rerank |

##### 4.19.3.4 `BeginAssetUploadParam`

| 字段 | 类型 | 必填 | 说明 |
|---|---|---|---|
| `assetId` | `String` | 否 | 可选的稳定资产标识，限定在当前租户、工作空间和知识库内。未指定 assetId 但提供 clientToken 时，按完整资源范围和 clientToken 稳定派生；两者均未提供时，每次请求创建新资产。指定已有资产且开始新会话时必须设置 overwrite=true；来源版本去重也要求指定稳定 assetId 和 overwrite=true。 |
| `overwrite` | `Boolean` | 否 | 默认 false。true 授权覆盖同一 assetId，但不强制重新导入；满足 sourceETag 去重条件时复用当前会话，否则创建新的上传会话和加工代次。旧发布结果在新结果处理成功前保持可用，不会原地覆盖旧会话的 OSS 对象。 |
| `fileName` | `String` | 是 | 原件文件名，最长 255 个字符；不得包含由客户端控制的 OSS 路径。；最长字符数 255 |
| `contentType` | `String` | 否 | 可选的原件 MIME 类型；省略时平台根据 fileName 推导。有效类型通过响应 contentType 和签名 headers 返回，上传时必须原样携带 Content-Type；CompleteAssetUpload 再与 OSS 对象核验。 |
| `metadata` | `List<Object>` | 否 | 资产级元数据键值对，仅允许 metadataSchema 声明的字段，value 使用字符串表示并按字段类型校验。value 省略、为 null 或空字符串时视为未提供，按 schema 中的固定值或系统变量自动填充；客户端显式覆盖固定值或系统变量字段时由后端拒绝。 |
| `metadata[].key` | `String` | 是 | metadataSchema 中声明的字段名；同一请求中不得重复。固定值及系统变量字段由服务端生成，不接受客户覆盖。；最长字符数 64 |
| `metadata[].value` | `String` | 否 | 按 schema 类型解析的字符串。上传时省略或空值表示未赋值，由 schema 填充；UpdateAsset 中省略、null 或空串表示删除该 key，未提交的 key 保持不变。DATETIME 接受 ISO 8601 含时区、yyyy-MM-dd HH:mm:ss 或 yyyy-MM-dd。；最长字符数 1024 |
| `sourceUri` | `String` | 否 | 可选的上游原件出处，最长 1024 个字符，由客户声明、系统不核实；用于 SOURCE_URI 系统变量，不传时该变量为空，事件流导入时由系统维护。；最长字符数 1024 |
| `sourceETag` | `String` | 否 | 可选的上游来源不透明版本标记，最长 1024 个字符；非 null 时不得为空字符串或仅包含空白，由后端校验。OSS 来源使用源对象 ETag，飞书来源可使用毫秒更新时间字符串。仅用于来源版本相等判断，不与目标 OSS 对象 ETag 比较，也不用于版本排序。指定稳定 assetId、overwrite=true 且来源身份及版本、导入参数和有效处理配置均未变化时可复用当前会话，是否提供 clientToken 不影响此规则；显式提供且命中最近 clientToken 时仍要求完整规范化请求相同。未提供 sourceETag 时不启用来源版本去重。；最长字符数 1024 |
| `sourceModifiedTime` | `Long` | 否 | 可选的上游源系统最后修改时间，epoch 毫秒，由客户声明、系统不核实；用于 SOURCE_MODIFIED_TIME 系统变量，不传时该变量为空，事件流导入时由系统维护。 |
| `chunkConfiguration` | `Object` | 否 | 仅对当前资产内容生效的分块策略快照；省略时使用知识库默认配置。maxChunkSize 以字符计，范围 1 至 6000，当前支持 AUTO 和 BY_SEPARATOR，其他限制见 KnowledgeBaseChunkConfigurationInput。 |
| `chunkConfiguration.strategy` | `String` | 是 | 创建和更新配置接受 AUTO（自动分块）和 BY_SEPARATOR（按分隔符分块）；响应还可包含 BY_LENGTH 和 BY_HEADING。；枚举：AUTO, BY_LENGTH, BY_SEPARATOR, BY_HEADING |
| `chunkConfiguration.separator` | `String` | 否 | BY_SEPARATOR 下必填且非空，按字面字符串整体匹配，不使用正则；其他策略忽略。；最长字符数 32 |
| `chunkConfiguration.maxChunkSize` | `Integer` | 否 | 1 至 6000 字符，沿用 EB 的字符长度口径，不是 Token 数；省略使用服务端默认值。；最小值 1；最大值 6000 |
| `chunkConfiguration.preprocessRules` | `Object` | 否 | 切分前的文本预处理规则。 |
| `chunkConfiguration.preprocessRules.replaceConsecutiveWhitespace` | `Boolean` | 否 | 是否将连续空格、换行、制表符替换为单个空格。 |
| `chunkConfiguration.preprocessRules.removeUrlsAndEmails` | `Boolean` | 否 | 是否在解析时删除 URL 和邮箱地址。 |
| `chunkConfiguration.overlapSize` | `Integer` | 否 | 仅 BY_LENGTH 生效，单位为字符，缺省为 0；有效值须大于等于 0 且小于有效 maxChunkSize，重叠后仍不超过最大分块长度。其他策略忽略，由后端按策略校验。 |
| `chunkConfiguration.headingLevel` | `Integer` | 否 | BY_HEADING 下必填且范围为 1 至 6。小于等于此级数的标题均作为边界；更深标题保留在正文，超长节按段落或句子回退，无标题文档退化为智能切分。其他策略忽略，由后端按策略校验。 |

##### 4.19.3.5 `CompleteAssetUploadParam`

| 字段 | 类型 | 必填 | 说明 |
|---|---|---|---|
| `uploadId` | `String` | 是 | BeginAssetUpload 返回的 uploadId，必须与资产当前上传会话及当前上传目标代次匹配。 |

##### 4.19.3.6 `ListAssetsParam`

| 字段 | 类型 | 必填 | 说明 |
|---|---|---|---|
| `fileNamePrefix` | `String` | 否 | 按原件文件名前缀过滤，最长 255 个字符；省略或空字符串表示不过滤。；最长字符数 255 |
| `status` | `String` | 否 | 按资产当前处理状态精确过滤；省略时不过滤。已删除资产不在列表中，status 为 DELETED 时返回空列表。；枚举：UPLOADING, PENDING, PROCESSING, COMPLETED, FAILED, DELETING, DELETED |
| `maxResults` | `Integer` | 否 | 单页最多返回的资产数，最大 100；省略或传 0 时采用默认值 20。；最小值 0；最大值 100 |
| `nextToken` | `String` | 否 | 上一次响应返回的不透明 nextToken；基于上传时间和 assetId 的复合游标，绑定资源作用域及筛选条件。首次不传，更换资源或筛选条件从第一页开始，不得解析或修改；不兼容或跨范围 token 返回 InvalidParameter，应清空后重新查询。覆盖上传会移动排序位置，分页不保证跨页快照。 |

##### 4.19.3.7 `UpdateAssetParam`

| 字段 | 类型 | 必填 | 说明 |
|---|---|---|---|
| `name` | `String` | 否 | 更新后的显示名称，最长 255 个字符，不改变原件内容。；最长字符数 255 |
| `enabled` | `Boolean` | 否 | false 时资产不参与普通查看、检索和下载。 |
| `metadata` | `List<Object>` | 否 | 仅允许 metadataSchema 声明的字段，按 key 增量合并，未提供的键保留；value 省略、为 null 或空字符串表示删除该键，空数组不修改任何键。固定值或系统变量字段不可由客户覆盖或删除，后端拒绝此类修改。影响检索投影的变更随新代次发布，发布前旧结果仍受当前权限、启用状态和删除状态校验；与 chunkConfiguration 同传时新分块使用合并后的元数据。 |
| `metadata[].key` | `String` | 是 | metadataSchema 中声明的字段名；同一请求中不得重复。固定值及系统变量字段由服务端生成，不接受客户覆盖。；最长字符数 64 |
| `metadata[].value` | `String` | 否 | 按 schema 类型解析的字符串。上传时省略或空值表示未赋值，由 schema 填充；UpdateAsset 中省略、null 或空串表示删除该 key，未提交的 key 保持不变。DATETIME 接受 ISO 8601 含时区、yyyy-MM-dd HH:mm:ss 或 yyyy-MM-dd。；最长字符数 1024 |
| `chunkConfiguration` | `Object` | 否 | 当前支持 AUTO 和 BY_SEPARATOR，maxChunkSize 为 1 至 6000 字符。UPLOADING 状态仅更新配置快照，确认上传后使用；COMPLETED 状态按新策略异步重新解析、切分和向量化，重建切片会覆盖人工正文及启停修改。FAILED 状态不支持重试，PENDING、PROCESSING、DELETING、DELETED 状态也返回 InvalidAssetState。异步处理成功并条件发布前，旧结果仍须通过当前权限、启用和删除状态校验；同请求 enabled=false 时立即停止普通读取。 |
| `chunkConfiguration.strategy` | `String` | 是 | 创建和更新配置接受 AUTO（自动分块）和 BY_SEPARATOR（按分隔符分块）；响应还可包含 BY_LENGTH 和 BY_HEADING。；枚举：AUTO, BY_LENGTH, BY_SEPARATOR, BY_HEADING |
| `chunkConfiguration.separator` | `String` | 否 | BY_SEPARATOR 下必填且非空，按字面字符串整体匹配，不使用正则；其他策略忽略。；最长字符数 32 |
| `chunkConfiguration.maxChunkSize` | `Integer` | 否 | 1 至 6000 字符，沿用 EB 的字符长度口径，不是 Token 数；省略使用服务端默认值。；最小值 1；最大值 6000 |
| `chunkConfiguration.preprocessRules` | `Object` | 否 | 切分前的文本预处理规则。 |
| `chunkConfiguration.preprocessRules.replaceConsecutiveWhitespace` | `Boolean` | 否 | 是否将连续空格、换行、制表符替换为单个空格。 |
| `chunkConfiguration.preprocessRules.removeUrlsAndEmails` | `Boolean` | 否 | 是否在解析时删除 URL 和邮箱地址。 |
| `chunkConfiguration.overlapSize` | `Integer` | 否 | 仅 BY_LENGTH 生效，单位为字符，缺省为 0；有效值须大于等于 0 且小于有效 maxChunkSize，重叠后仍不超过最大分块长度。其他策略忽略，由后端按策略校验。 |
| `chunkConfiguration.headingLevel` | `Integer` | 否 | BY_HEADING 下必填且范围为 1 至 6。小于等于此级数的标题均作为边界；更深标题保留在正文，超长节按段落或句子回退，无标题文档退化为智能切分。其他策略忽略，由后端按策略校验。 |

##### 4.19.3.8 `ListChunksParam`

| 字段 | 类型 | 必填 | 说明 |
|---|---|---|---|
| `assetId` | `String` | 否 | 可选。指定时仅查询该资产当前已发布代次的 Chunk；省略时查询整个知识库。 |
| `keyword` | `String` | 否 | 按切片正文关键词过滤，最长 1024 个字符；仅指定 assetId 时允许使用，否则返回 InvalidParameter。；最长字符数 1024 |
| `enabled` | `Boolean` | 否 | true 仅查询启用的切片，false 仅查询禁用的切片；省略时不按启用状态过滤。 |
| `maxResults` | `Integer` | 否 | 取值范围为 0～100；省略或传入 0 时按 20 返回。；最小值 0；最大值 100 |
| `nextToken` | `String` | 否 | 上一次响应返回的 nextToken，绑定租户、工作空间、知识库、过滤条件和排序，不可跨范围复用。指定 assetId 时还绑定当前发布结果，发布结果变化返回 VersionConflict（409）。跨资产分页按 assetId、chunkSeq 排序，不承诺全库快照。 |

##### 4.19.3.9 `UpdateChunkParam`

| 字段 | 类型 | 必填 | 说明 |
|---|---|---|---|
| `chunkToken` | `String` | 是 | 原样回传 GetChunk、ListChunks 或 SearchKnowledgeBase 返回的 chunkToken，不解析或自行生成；请求开始时已过期返回 Chunk.VersionConflict。 |
| `content` | `String` | 否 | 替换切片正文，最长 32768 个字符；新代次发布前重新生成受影响向量。省略时保留原正文。；最长字符数 32768 |
| `enabled` | `Boolean` | 否 | true 启用，false 禁用；纯启停只修改请求开始确定的已发布结果，期间不追随新结果。索引异步同步，检索可能短暂延迟。省略时保留原启用状态。 |

##### 4.19.3.10 `UpdateChunksParam`

| 字段 | 类型 | 必填 | 说明 |
|---|---|---|---|
| `chunks` | `List<Object>` | 是 | 1 至 100 项，chunkSeq 不得重复。按请求开始读取的已发布结果校验所有令牌并固定写入目标。 |
| `chunks[].chunkSeq` | `Integer` | 是 | 切片序号；最小值 1 |
| `chunks[].chunkToken` | `String` | 是 | 原样回传查询返回的 chunkToken，请求开始已过期返回 Chunk.VersionConflict。 |
| `chunks[].enabled` | `Boolean` | 是 | 是否启用 |

##### 4.19.3.11 `SearchKnowledgeBaseParam`

| 字段 | 类型 | 必填 | 说明 |
|---|---|---|---|
| `query` | `String` | 是 | 关键词检索与向量检索均基于该文本，最长 4096 个字符。；最长字符数 4096 |
| `mode` | `String` | 否 | KEYWORD 为关键词检索，VECTOR 为向量检索，HYBRID 为混合检索。省略时使用知识库配置，未配置时默认 HYBRID。；枚举：KEYWORD, VECTOR, HYBRID |
| `topK` | `Integer` | 否 | 取值范围为 1～100；省略时使用知识库配置，未配置时默认 10。权限和过滤校验后实际结果数可能更少。；最小值 1；最大值 100 |
| `metadataFilter` | `String` | 否 | 按文档元数据过滤检索结果的 JSON 表达式树，最长 8192 个字符。逻辑节点为 {"AndAll":[子节点...]}（全部满足）、{"OrAll":[子节点...]}（任一满足）、{"NotAll":[子节点...]}（全部不满足），支持嵌套。叶子为 {"Key":字段名,"Operator":操作符,"Value":值}，In、NotIn 使用 "Values":[值...]。操作符为 Equals、NotEquals、In、NotIn、GreaterThan、GreaterThanOrEqual、LessThan、LessThanOrEqual、StartsWith、StringContains；范围操作只适用于 LONG、DOUBLE、DATETIME，字符串操作只适用于 STRING。字段必须在知识库 metadataSchema 中声明；嵌套深度不超过 5，叶子条件总数不超过 20。DATETIME 值接受含时区 ISO-8601、yyyy-MM-dd HH:mm:ss 或 yyyy-MM-dd。不接受 OTS DSL、系统字段或租户控制字段。；最长字符数 8192 |
| `rerank` | `Boolean` | 否 | 适用于 KEYWORD、VECTOR、HYBRID 全部模式。显式值覆盖知识库配置；省略时使用知识库配置，未配置时默认 false。 |
| `rrfK` | `Integer` | 否 | 本次请求覆盖知识库的 RRF 融合参数，仅 HYBRID 模式生效，必须大于 0。省略时使用知识库配置，未配置时默认 60。；最小值 1 |
| `rankAlgorithm` | `String` | 否 | RRF 为倒数排名融合，WEIGHTED 为加权归一融合。仅 HYBRID 模式生效；非 HYBRID 模式显式传入 WEIGHTED 返回 InvalidParameter。省略时使用知识库配置，未配置时默认 RRF。；枚举：RRF, WEIGHTED |
| `vectorWeight` | `Double` | 否 | WEIGHTED 融合的向量路权重，范围 [0, 1]，关键词路权重为 1 减去该值。省略时使用知识库配置，未配置时默认 0.7。；最小值 0；最大值 1 |
| `rerankModel` | `String` | 否 | 启用重排时在全部检索模式生效。取值为 qwen3-rerank、qwen3.7-text-rerank、gte-rerank-v2、qwen3-vl-rerank。省略时使用知识库配置，未配置时默认 qwen3-rerank。不同模型的分数分布不可横向比较，同一知识库建议固定使用同一模型。；枚举：qwen3-rerank, qwen3.7-text-rerank, gte-rerank-v2, qwen3-vl-rerank |

#### 4.19.4 原生返回 DTO 字段

字段可按状态省略；以下不是要求每次响应都包含全部字段。列表结果的 `items` 元素使用对应实体 DTO。

##### 4.19.4.1 `KnowledgeBaseResult`

| 字段 | 类型 | 必填 | 说明 |
|---|---|---|---|
| `knowledgeBaseId` | `String` | 否 | 平台生成的稳定知识库 ID，持久化绑定 tenantId 和 workspaceId；查询和变更必须同时校验三者，不得仅凭 ID 访问。 |
| `tenantId` | `String` | 否 | 只读租户归属，由 Magic 根据可信网关调用身份解析并在创建时绑定，与所属工作空间的租户一致；不接受客户端指定或修改。 |
| `workspaceId` | `String` | 否 | 资源所属的 AgentCore 工作空间。 |
| `name` | `String` | 否 | 知识库显示名称。 |
| `description` | `String` | 否 | 知识库描述。 |
| `status` | `String` | 否 | GetKnowledgeBase 和 ListKnowledgeBases 可查询创建进度：Creating 为创建中，Active 为创建成功，CreateFailed 为创建失败。删除受理响应可返回 Deleting、DeleteFailed 或 Deleted；删除受理后 GetKnowledgeBase 返回资源不存在，ListKnowledgeBases 不再显示该资源，后台继续清理。创建失败原因见 lastError。；枚举：Creating, Active, CreateFailed, Deleting, DeleteFailed, Deleted |
| `embeddingModel` | `String` | 否 | 实际生效的模型名称，创建后不可修改；默认 text-embedding-v4。；枚举：text-embedding-v3, text-embedding-v4, qwen3.7-text-embedding, qwen3.7-text-embedding-flash |
| `embeddingDimension` | `Integer` | 否 | 实际生效的向量维度，默认 1024，创建后不可修改。 |
| `chunkConfiguration` | `Object` | 否 | 已解析默认值的有效配置，仅影响后续新上传或显式重新处理的资产。 |
| `chunkConfiguration.strategy` | `String` | 是 | 创建和更新配置接受 AUTO（自动分块）和 BY_SEPARATOR（按分隔符分块）；响应还可包含 BY_LENGTH 和 BY_HEADING。；枚举：AUTO, BY_LENGTH, BY_SEPARATOR, BY_HEADING |
| `chunkConfiguration.separator` | `String` | 否 | BY_SEPARATOR 下必填且非空，按字面字符串整体匹配，不使用正则；其他策略忽略。；最长字符数 32 |
| `chunkConfiguration.maxChunkSize` | `Integer` | 否 | 1 至 6000 字符，沿用 EB 的字符长度口径，不是 Token 数；省略使用服务端默认值。；最小值 1；最大值 6000 |
| `chunkConfiguration.overlapSize` | `Integer` | 否 | 仅 BY_LENGTH 生效，单位为字符，缺省为 0；有效值须大于等于 0 且小于有效 maxChunkSize，重叠后仍不超过最大分块长度。其他策略忽略，由后端按策略校验。 |
| `chunkConfiguration.headingLevel` | `Integer` | 否 | BY_HEADING 下必填且范围为 1 至 6。小于等于此级数的标题均作为边界；更深标题保留在正文，超长节按段落或句子回退，无标题文档退化为智能切分。其他策略忽略，由后端按策略校验。 |
| `chunkConfiguration.preprocessRules` | `Object` | 否 | 切分前的文本预处理规则。 |
| `chunkConfiguration.preprocessRules.replaceConsecutiveWhitespace` | `Boolean` | 否 | 是否将连续空格、换行、制表符替换为单个空格。 |
| `chunkConfiguration.preprocessRules.removeUrlsAndEmails` | `Boolean` | 否 | 是否在解析时删除 URL 和邮箱地址。 |
| `searchConfiguration` | `Object` | 否 | 已解析平台默认值的有效检索配置，可由单次检索请求覆盖。 |
| `searchConfiguration.mode` | `String` | 否 | KEYWORD 为关键词检索，VECTOR 为向量检索，HYBRID 为混合检索。请求优先于知识库配置，均未配置时使用 HYBRID。；枚举：KEYWORD, VECTOR, HYBRID |
| `searchConfiguration.topK` | `Integer` | 否 | 最多返回 100 条。请求优先于知识库配置，均未配置时使用 10；权限和发布版本过滤后可能不足该数量。；最小值 1；最大值 100 |
| `searchConfiguration.rankAlgorithm` | `String` | 否 | RRF 为倒数排名融合，WEIGHTED 为加权归一融合。仅 HYBRID 生效，系统默认 RRF。；枚举：RRF, WEIGHTED |
| `searchConfiguration.rrfK` | `Integer` | 否 | RRF 的 k 参数，系统默认 60，必须大于 0。；最小值 1 |
| `searchConfiguration.vectorWeight` | `Double` | 否 | WEIGHTED 的向量路权重，系统默认 0.7，关键词路权重为 1 减去此值。；最小值 0；最大值 1 |
| `searchConfiguration.rerankEnabled` | `Boolean` | 否 | 适用于三种检索模式；请求显式指定时覆盖本配置，均未配置时为 false。 |
| `searchConfiguration.rerankModel` | `String` | 否 | 支持 qwen3-rerank、qwen3.7-text-rerank、gte-rerank-v2、qwen3-vl-rerank；请求优先于本配置，均未配置时使用 qwen3-rerank。；枚举：qwen3-rerank, qwen3.7-text-rerank, gte-rerank-v2, qwen3-vl-rerank |
| `lastError` | `Object` | 否 | 生命周期操作失败时的脱敏错误摘要。 |
| `lastError.code` | `String` | 否 | 稳定的产品错误码；不返回内部任务标识、堆栈或存储地址。 |
| `lastError.message` | `String` | 否 | 可向用户展示的脱敏错误摘要。 |
| `createdAt` | `String` | 否 | ISO 8601 UTC 时间。 |
| `updatedAt` | `String` | 否 | ISO 8601 UTC 时间。 |
| `regionId` | `String` | 否 | 知识库所在地域，与所属工作空间一致，由服务端维护。 |
| `metadataSchema` | `List<Object>` | 否 | 创建时确定，创建后不可修改；包含常量或系统变量配置。 |
| `metadataSchema[].name` | `String` | 是 | 工作空间内知识库的元数据字段名；同一 schema 中唯一，不得占用系统控制字段。；最长字符数 64 |
| `metadataSchema[].type` | `String` | 是 | STRING、LONG、DOUBLE、BOOLEAN 或 DATETIME。上传和更新的字符串 value 由后端按此类型解析；不接受嵌套对象。；枚举：STRING, LONG, DOUBLE, BOOLEAN, DATETIME |
| `metadataSchema[].valueMode` | `String` | 是 | CONSTANT 表示常量：value 非空时使用固定值，未配置值时由上传赋值；SYSTEM_VARIABLE 表示由系统生成，客户不得覆盖。schema 创建后不可修改。；枚举：CONSTANT, SYSTEM_VARIABLE |
| `metadataSchema[].value` | `String` | 否 | 固定值或系统变量名。沿用 DOCUMENT_NAME、FILE_TYPE、FILE_SIZE、DOCUMENT_UPLOAD_TIME、SOURCE_TYPE、SOURCE_URI、SOURCE_MODIFIED_TIME；DOCUMENT_* 在本接口中指资产原件，变量名保留 EB 兼容性。；最长字符数 255 |

##### 4.19.4.2 `AssetResult`

| 字段 | 类型 | 必填 | 说明 |
|---|---|---|---|
| `assetId` | `String` | 否 | 资产的稳定 ID。新建时可指定；未指定 assetId 但提供 clientToken 时由平台按资源范围和 clientToken 稳定派生，两者均未提供时每次请求创建新资产。overwrite=true 可以为同一资产登记新的上传会话，新结果发布前继续使用旧发布版本。 |
| `knowledgeBaseId` | `String` | 否 | 资产所属知识库。 |
| `workspaceId` | `String` | 否 | 资产所属工作空间。 |
| `name` | `String` | 否 | 默认采用上传文件名，可通过 UpdateAsset 修改显示名称。 |
| `fileName` | `String` | 否 | 当前上传原件的文件名；修改显示名称不改变此值。 |
| `contentType` | `String` | 否 | 该资产上传原件的 MIME 类型。 |
| `sizeBytes` | `Long` | 否 | 当前原件字节数；上传确认前不返回，确认后返回经 OSS HEAD 校验的实际大小。 |
| `chunkCount` | `Integer` | 否 | 当前已发布结果的 Chunk 总数，首次发布前为 0；重新分块或编辑处理中仍统计已发布结果。 |
| `sourceType` | `String` | 否 | 资产导入渠道，如 UPLOAD、OSS；由平台根据可信接入路径记录，不用于授予访问权限。 |
| `sourceUri` | `String` | 否 | 原件来源的 URI，仅用于溯源，不是下载授权，也不触发服务端抓取。 |
| `sourceModifiedTime` | `Long` | 否 | 源文件最后修改时间，UTC epoch 毫秒；未提供时不返回。 |
| `chunkConfiguration` | `Object` | 否 | 本次资产处理使用的有效分块配置。上传显式配置优先于知识库默认值；后续知识库配置修改不改变该快照。 |
| `chunkConfiguration.strategy` | `String` | 是 | 创建和更新配置接受 AUTO（自动分块）和 BY_SEPARATOR（按分隔符分块）；响应还可包含 BY_LENGTH 和 BY_HEADING。；枚举：AUTO, BY_LENGTH, BY_SEPARATOR, BY_HEADING |
| `chunkConfiguration.separator` | `String` | 否 | BY_SEPARATOR 下必填且非空，按字面字符串整体匹配，不使用正则；其他策略忽略。；最长字符数 32 |
| `chunkConfiguration.maxChunkSize` | `Integer` | 否 | 1 至 6000 字符，沿用 EB 的字符长度口径，不是 Token 数；省略使用服务端默认值。；最小值 1；最大值 6000 |
| `chunkConfiguration.overlapSize` | `Integer` | 否 | 仅 BY_LENGTH 生效，单位为字符，缺省为 0；有效值须大于等于 0 且小于有效 maxChunkSize，重叠后仍不超过最大分块长度。其他策略忽略，由后端按策略校验。 |
| `chunkConfiguration.headingLevel` | `Integer` | 否 | BY_HEADING 下必填且范围为 1 至 6。小于等于此级数的标题均作为边界；更深标题保留在正文，超长节按段落或句子回退，无标题文档退化为智能切分。其他策略忽略，由后端按策略校验。 |
| `chunkConfiguration.preprocessRules` | `Object` | 否 | 切分前的文本预处理规则。 |
| `chunkConfiguration.preprocessRules.replaceConsecutiveWhitespace` | `Boolean` | 否 | 是否将连续空格、换行、制表符替换为单个空格。 |
| `chunkConfiguration.preprocessRules.removeUrlsAndEmails` | `Boolean` | 否 | 是否在解析时删除 URL 和邮箱地址。 |
| `status` | `String` | 否 | 文档当前上传或处理状态。上传、重建和 Chunk 正文编辑均通过 GetAsset 轮询；PENDING 为等待处理，PROCESSING 为正在处理，完成发布后为 COMPLETED，最终失败为 FAILED 并返回 lastError。不表示某次历史请求的结果。首次处理失败没有可读结果；覆盖上传、重建或编辑期间以及失败后，已发布结果在启用和删除状态允许时仍可读。；枚举：UPLOADING, PENDING, PROCESSING, COMPLETED, FAILED, DELETING, DELETED |
| `enabled` | `Boolean` | 否 | 禁用后不参与普通查看、检索和下载；管理接口仍受管理权限控制。 |
| `publishedResultAvailable` | `Boolean` | 否 | 已发布版本存在且资产未禁用、未删除时为 true；重新分块或编辑失败时可能仍为 true，首次处理失败时为 false。 |
| `lastError` | `Object` | 否 | 当前上传或处理的脱敏错误；不含内部凭据、路径和运行标识。 |
| `lastError.code` | `String` | 否 | 稳定的产品错误码；不返回内部任务标识、堆栈或存储地址。 |
| `lastError.message` | `String` | 否 | 可向用户展示的脱敏错误摘要。 |
| `createdAt` | `String` | 否 | ISO 8601 UTC 时间。 |
| `updatedAt` | `String` | 否 | ISO 8601 UTC 时间。 |
| `metadata` | `List<Object>` | 否 | 已生效的完整元数据键值列表，含常量和系统变量结果；涉及检索投影的补丁在新结果发布前不覆盖旧生效值。 |
| `metadata[].key` | `String` | 是 | metadataSchema 中声明的字段名；同一请求中不得重复。固定值及系统变量字段由服务端生成，不接受客户覆盖。；最长字符数 64 |
| `metadata[].value` | `String` | 否 | 按 schema 类型解析的字符串。上传时省略或空值表示未赋值，由 schema 填充；UpdateAsset 中省略、null 或空串表示删除该 key，未提交的 key 保持不变。DATETIME 接受 ISO 8601 含时区、yyyy-MM-dd HH:mm:ss 或 yyyy-MM-dd。；最长字符数 1024 |

##### 4.19.4.3 `ChunkResult`

| 字段 | 类型 | 必填 | 说明 |
|---|---|---|---|
| `assetId` | `String` | 否 | Chunk 所属资产。 |
| `chunkSeq` | `Integer` | 否 | 已发布资产内从 1 开始的逻辑序号；重切分可能改变序号，编辑时须同时回传该项 chunkToken。；最小值 1 |
| `chunkToken` | `String` | 否 | 更新时原样回传的不透明令牌；请求开始时按当前发布结果校验，已过期则报错。纯启停开始后不追随并发发布的新结果，不解析或自行生成。 |
| `fileName` | `String` | 否 | 该已发布 Chunk 对应的原件文件名。 |
| `content` | `String` | 否 | 当前已发布 Chunk 正文。 |
| `titlePath` | `String` | 否 | Chunk 所在的标题层级路径；不可定位时不返回。 |
| `sourceLocation` | `String` | 否 | 沿用 EB 定位形式，如 PDF 的 p.3、PPT 的 s.2 或表格工作表名。人工编辑使映射失效时不返回旧位置。 |
| `chunkSize` | `Integer` | 否 | Chunk 正文的 UTF-16 码元数量，沿用 EB 的 ChunkSize 口径。 |
| `createdAt` | `String` | 否 | ISO 8601 UTC 时间。 |
| `updatedAt` | `String` | 否 | ISO 8601 UTC 时间。 |
| `enabled` | `Boolean` | 否 | 禁用的 Chunk 不参与检索；Chunk 运维查询仍须管理权限。 |

##### 4.19.4.4 `BeginAssetUploadResult`

| 字段 | 类型 | 必填 | 说明 |
|---|---|---|---|
| `assetId` | `String` | 否 | 本次上传所属资产的稳定 ID。 |
| `uploadId` | `String` | 否 | 本次上传会话的稳定标识，完成 PUT 上传后调用 CompleteAssetUpload 时必传。客户端提供的 clientToken 命中最近一次 Begin 保存的 token 且规范化请求相同，或指定稳定 assetId、overwrite=true 并满足 sourceETag 去重条件时复用当前 uploadId 和加工代次；来源版本去重不要求提供 clientToken。其他合法的新上传意图生成新的 uploadId 和内部原件路径，未提供 clientToken 不保证跨请求重试幂等。 |
| `status` | `String` | 否 | 新登记上传为 UPLOADING；客户端 token 幂等重放（须显式提供并命中最近一次 Begin 保存的 token）或来源版本去重均返回实际状态，仅 UPLOADING 且上传意图有效时可签发 URL。携带 sourceETag 的 Begin 复用当前上传目标时，可返回 PENDING、PROCESSING 或 COMPLETED，无需再次上传或确认；PENDING 按相同 taskKey 补交调度，不递增加工代次。显式提供相同 clientToken 且未传 sourceETag 的 PENDING 重放仍须通过 CompleteAssetUpload 补交调度。版本相同不表示处理完成。客户端 token 幂等命中 FAILED 时返回失败状态；新的上传意图遇到 FAILED 或上传意图过期时按规则创建新会话。；枚举：UPLOADING, PENDING, PROCESSING, COMPLETED, FAILED, DELETING, DELETED |
| `contentType` | `String` | 否 | 平台校验或推导后的原件 MIME 类型；返回上传签名时与 headers 中的 Content-Type 一致，上传必须原样携带。 |
| `uploadUrl` | `String` | 否 | 仅限该资产原件对象的短期预签名 PUT URL，统一使用 OSS 公网地址；仅 UPLOADING 且上传意图有效时返回。客户端 token 幂等重放（须显式提供并命中最近一次 Begin 保存的 token）或来源版本去重命中有效上传会话时刷新同一对象路径的签名，不用于覆盖已确认上传的原件；PENDING、PROCESSING、COMPLETED 或 FAILED 均不返回。不得记录到普通日志。 |
| `expiresAt` | `String` | 否 | ISO 8601 UTC 时间，仅随有效 UPLOADING 会话的 uploadUrl 返回；客户端 token 幂等重放（须显式提供并命中最近一次 Begin 保存的 token）或来源版本去重命中有效上传会话时可获取刷新后的签名。签名过期不等于上传意图过期。 |
| `headers` | `Object` | 否 | 仅随有效 UPLOADING 会话的 uploadUrl 返回。上传必须原样带入的签名请求头，包括 Content-Type 及不可覆盖写入约束所需的头；不得自行增加、更改或省略参与签名的头。旧上传地址也不得改写已存在的原件对象。 |

##### 4.19.4.5 `AssetDownloadUrlResult`

| 字段 | 类型 | 必填 | 说明 |
|---|---|---|---|
| `assetId` | `String` | 否 | 下载目标资产。 |
| `downloadUrl` | `String` | 否 | 仅授权下载该已发布 original 对象的短期预签名 GET URL，统一使用 OSS 公网地址；不返回长期凭据，不记入普通日志。 |
| `expiresAt` | `String` | 否 | ISO 8601 UTC 时间。 |
| `fileName` | `String` | 否 | 已发布原件的文件名。 |
| `contentType` | `String` | 否 | 已发布原件的 MIME 类型。 |

##### 4.19.4.6 `UpdateChunksResult`

| 字段 | 类型 | 必填 | 说明 |
|---|---|---|---|
| `assetId` | `String` | 否 | 处理目标资产。 |
| `knowledgeBaseId` | `String` | 否 | 目标知识库。 |
| `workspaceId` | `String` | 否 | 目标工作空间。 |
| `status` | `String` | 否 | UpdateChunk 或 UpdateChunks 的受理或执行结果；同步 Chunk 启停响应的 COMPLETED 仅表示本次写入结束，不改变资产原处理状态。异步内容编辑的受理和幂等重放结果不代表文档当前状态，文档状态通过 GetAsset 查询。；枚举：UPLOADING, PENDING, PROCESSING, COMPLETED, FAILED, DELETING, DELETED |
| `publishedResultAvailable` | `Boolean` | 否 | 考虑禁用和墓碑后的已发布结果可用性。 |
| `chunkUpdate` | `Object` | 否 | UpdateChunk 或 UpdateChunks 返回的逐项结果。同步启停直接返回最终结果；异步内容编辑返回受理结果，幂等重放返回已记录的请求结果。文档当前状态通过 GetAsset 查询，GetAsset 不返回此字段。逐项结果不由接口顶层 success 表示。 |
| `chunkUpdate.clientToken` | `String` | 否 | 仅异步内容编辑返回原 UpdateChunk 的 clientToken，用于幂等重试；GetAsset 不接收或返回 clientToken。纯启停不创建异步回执。同一资产内不同参数复用同 token 返回 IdempotencyConflict。 |
| `chunkUpdate.results` | `List<Object>` | 否 | 本次 UpdateChunk 或 UpdateChunks 的逐项结果。纯启停同步返回 SUCCEEDED/FAILED，批量允许部分成功；内容编辑先返回 ACCEPTED，幂等重放可返回已记录的处理结果。当前文档是否完成通过 GetAsset 的 status 判断。逐项结果与顶层 success 独立。 |
| `chunkUpdate.results[].chunkSeq` | `Integer` | 否 | 本次修改的目标序号。 |
| `chunkUpdate.results[].status` | `String` | 否 | ACCEPTED 表示内容编辑已受理但未完成；SUCCEEDED 表示纯启停已写入请求开始确定的目标或内容编辑已发布；不承诺并发发布的新结果继承启停。FAILED 表示该项未完成。；枚举：ACCEPTED, SUCCEEDED, FAILED |
| `chunkUpdate.results[].success` | `Boolean` | 否 | 仅终态返回：SUCCEEDED 为 true，FAILED 为 false；ACCEPTED 时不返回，不能将已受理当成写入成功。与表示请求受理或查询成功的接口顶层 success 独立。 |
| `chunkUpdate.results[].failureReason` | `String` | 否 | 失败时的脱敏原因；不包含内部任务、执行或物理存储标识。 |
| `chunkUpdate.totalCount` | `Integer` | 否 | 本次提交的 Chunk 数量；UpdateChunk 为 1，UpdateChunks 为 1 至 100。 |
| `chunkUpdate.failedCount` | `Integer` | 否 | 本次 FAILED 项数量；异步内容编辑仍为 ACCEPTED 时，不能将 0 视为修改成功。 |
| `chunkUpdate.expiresAt` | `String` | 否 | 预留的幂等结果保留截止时间，当前未输出；不作为文档状态查询或自动重试的依据。 |
| `lastError` | `Object` | 否 | 当前处理的脱敏错误摘要。 |
| `lastError.code` | `String` | 否 | 稳定的产品错误码；不返回内部任务标识、堆栈或存储地址。 |
| `lastError.message` | `String` | 否 | 可向用户展示的脱敏错误摘要。 |
| `updatedAt` | `String` | 否 | ISO 8601 UTC 时间。 |

##### 4.19.4.7 `SearchKnowledgeBaseResult`

| 字段 | 类型 | 必填 | 说明 |
|---|---|---|---|
| `timeSpent` | `Long` | 否 | 本次知识库检索的服务端处理耗时，单位毫秒。 |
| `scoreType` | `String` | 否 | keyword、vector、rrf、weighted 或 rerank，标明实际最终排序阶段；不替代 scores 明细。；枚举：keyword, vector, rrf, weighted, rerank |
| `chunks` | `List<Object>` | 否 | 最终授权且已发布的候选；可能少于 topK。后端失败返回错误，不以空结果伪装成功。 |
| `chunks[].assetId` | `String` | 否 | 命中 Chunk 所属资产。 |
| `chunks[].assetName` | `String` | 否 | 命中资产的显示名称。 |
| `chunks[].chunkSeq` | `Integer` | 否 | 已发布资产内从 1 开始的逻辑序号。 |
| `chunks[].chunkToken` | `String` | 否 | 更新时原样回传的不透明令牌；请求开始时按当前发布结果校验，已过期则报错。纯启停开始后不追随并发发布的新结果，不解析或自行生成。 |
| `chunks[].fileName` | `String` | 否 | 与已发布原件一致的文件名，不受资产显示名称修改影响。 |
| `chunks[].content` | `String` | 否 | 通过权限、启用状态和发布版本校验的 Chunk 正文。 |
| `chunks[].titlePath` | `String` | 否 | 命中 Chunk 所属标题层级；不可定位时不返回。 |
| `chunks[].sourceLocation` | `String` | 否 | PDF 页如 p.3、PPT 页如 s.2 或工作表名；不可映射时不返回。 |
| `chunks[].score` | `Double` | 否 | 按 scoreType 解释的排序分数，不保证归一化；不同模式或查询间不可直接比较。 |
| `chunks[].scores` | `Object` | 否 | 保留向量、关键词、融合、重排四阶段归一化分数明细，未参与的阶段不返回。 |
| `chunks[].scores.vector` | `Double` | 否 | 向量通道归一化分数，未参与时不返回。 |
| `chunks[].scores.keyword` | `Double` | 否 | 关键词通道归一化分数，未参与时不返回。 |
| `chunks[].scores.fusion` | `Double` | 否 | 融合阶段归一化分数，未参与时不返回。 |
| `chunks[].scores.rerank` | `Double` | 否 | 重排阶段归一化分数，未参与时不返回。 |

### 4.20 知识库飞书和 OSS 来源（7 项）

实现：`DeveloperKnowledgeBaseSourceController`。调用 EventBridge 已有公共 API 管理指向指定知识库的来源。来源配置、角色与字段说明见[本节详细说明](#knowledge-base-source-api-details)。

先创建知识库，再创建来源，最后显式启动导入；创建或更新来源不会自动启动。Get/Update/Start/Pause/Delete 均校验事件流的实际目标工作空间和知识库。当前按控制台的单次整文件导入模式使用。

| 方法 | 完整路径 | 用途 | 入参（不重复列路径参数） | 返回业务数据 |
|---|---|---|---|---|
| POST | `/api/developer/workspaces/{workspaceId}/knowledge-bases/{knowledgeBaseId}/sources` | 创建来源 | Body：`CreateKnowledgeBaseSourceParam` | `CreateKnowledgeBaseSourceResult` |
| GET | `/api/developer/workspaces/{workspaceId}/knowledge-bases/{knowledgeBaseId}/sources` | 查询来源列表 | Query：`ListKnowledgeBaseSourcesParam` | `AgentCorePageResult<KnowledgeBaseSourceResult>` |
| GET | `/api/developer/workspaces/{workspaceId}/knowledge-bases/{knowledgeBaseId}/sources/{sourceName}` | 查询来源详情 | — | `KnowledgeBaseSourceResult` |
| PUT | `/api/developer/workspaces/{workspaceId}/knowledge-bases/{knowledgeBaseId}/sources/{sourceName}` | 更新来源 | Body：`UpdateKnowledgeBaseSourceParam` | `无业务数据` |
| POST | `/api/developer/workspaces/{workspaceId}/knowledge-bases/{knowledgeBaseId}/sources/{sourceName}/start` | 启动来源 | — | 无业务数据 |
| POST | `/api/developer/workspaces/{workspaceId}/knowledge-bases/{knowledgeBaseId}/sources/{sourceName}/pause` | 暂停来源 | — | 无业务数据 |
| DELETE | `/api/developer/workspaces/{workspaceId}/knowledge-bases/{knowledgeBaseId}/sources/{sourceName}` | 删除来源 | — | 无业务数据 |

<a id="knowledge-base-source-api-details"></a>

#### 4.20.1 底层操作与来源配置语义

来源路由前缀为 `N/{knowledgeBaseId}/sources`，以下记作 `KS`。这是 Fun-AgentCore 的来源管理 API，底层调用 EventBridge 已有 API；AgentCore 的 17 个知识库 Action 不包含独立的飞书/OSS 来源 Action。

| 方法 | 路径 | 底层 Action | 请求 | 返回业务数据 |
|---|---|---|---|---|
| POST | `KS` | `CreateEventStreaming` | `CreateKnowledgeBaseSourceParam` | `CreateKnowledgeBaseSourceResult` |
| GET | `KS` | `ListEventStreamings` | `ListKnowledgeBaseSourcesParam` | `AgentCorePageResult<KnowledgeBaseSourceResult>` |
| GET | `KS/{sourceName}` | `GetEventStreaming` | — | `KnowledgeBaseSourceResult` |
| PUT | `KS/{sourceName}` | `UpdateEventStreaming` | `UpdateKnowledgeBaseSourceParam` | 无业务数据 |
| POST | `KS/{sourceName}/start` | `StartEventStreaming` | — | 无业务数据 |
| POST | `KS/{sourceName}/pause` | `PauseEventStreaming` | — | 无业务数据 |
| DELETE | `KS/{sourceName}` | `DeleteEventStreaming` | — | 无业务数据 |

来源名 `sourceName` 对应 `eventStreamingName`，由调用方指定，须满足 EventBridge 命名与账号地域范围内唯一性要求。创建和启动是两次调用，修改不会自动重新启动。按控制台使用 `loadMode=single` 的单次导入；它不是持续同步承诺。

Fun-AgentCore 固定来源目标为路径指定的工作空间和知识库，并写入对应标签。查询/修改/启动/暂停/删除时检查实际 Sink，不能使用来源名操作其他知识库的来源。列表按标签查询并校验 Sink，保留上游游标；如果过滤掉非本知识库结果，则省略总数。

用户页面创建来源时使用管理员预先授权的 `AliyunAgentCoreKnowledgeBaseDefaultRole`，不向普通用户展示角色配置；OSS 的读取与知识库写入使用同一默认角色。编辑已有来源时保留原有角色，飞书密钥不回显，留空时不提交。部署授权步骤见 [部署指南](DEPLOYMENT.md#知识库来源的默认执行角色)。API 调用方仍按下面的 DTO 传入角色名称。

#### 4.20.2 创建与更新参数

`CreateKnowledgeBaseSourceParam` 和 `UpdateKnowledgeBaseSourceParam` 共用以下配置；PUT 需要重新提交目标来源配置，不是局部 PATCH。

| 字段 | 类型 | 必填 | 说明 |
|---|---|---|---|
| `eventStreamingName` | String | 创建时是 | 更新使用路径中的 `sourceName`，body 不传该字段 |
| `description` | String | 否 | 来源描述 |
| `filterPattern` | String | 否 | JSON 过滤规则字符串，默认 `"{}"` |
| `source` | KnowledgeBaseSourceParameters | 是 | 按来源选择 `sourceOSSParameters` 或 `sourceFeiShuDocsParameters` |
| `roleName` | String | 是 | 写入知识库的 RAM 角色名称；Sink 的 workspaceId、knowledgeBaseId 由路径固定 |
| `runOptions` | KnowledgeBaseSourceRunOptions | 否 | 运行配置，省略时使用 `errorsTolerance=NONE` |

OSS 来源：

```json
{
  "eventStreamingName": "kb-documents-oss",
  "roleName": "knowledge-base-write-role",
  "source": {
    "sourceOSSParameters": {
      "roleName": "oss-read-role",
      "bucketName": "example-documents",
      "prefix": "manuals/",
      "fileExtensions": ["pdf", "txt"]
    }
  }
}
```

飞书来源：

```json
{
  "eventStreamingName": "kb-documents-feishu",
  "roleName": "knowledge-base-write-role",
  "source": {
    "sourceFeiShuDocsParameters": {
      "appId": "example-app-id",
      "appSecret": "example-app-secret",
      "knowledgeSpaceName": "example-knowledge-space"
    }
  }
}
```

飞书应用必须具备目标文档的读取权限；OSS 来源需具备相应 Bucket/对象读取权限，目标角色需具备知识库写入权限。服务端账号鉴权和来源系统授权分别配置。更新飞书来源时不传 `appSecret` 表示使用上游已有密钥，不要用空字符串代替省略。

`KnowledgeBaseSourceParameters`：

| 字段 | 类型 | 说明 |
|---|---|---|
| `sourceOSSParameters.roleName` | String | OSS 读取角色 |
| `sourceOSSParameters.bucketName` | String | OSS Bucket |
| `sourceOSSParameters.prefix` | String | 对象前缀 |
| `sourceOSSParameters.loadMode` | String | 默认 `single`，单次导入 |
| `sourceOSSParameters.loadFormat` | String | 默认 `binary`，整文件传给知识库解析 |
| `sourceOSSParameters.delimiter` | String | EventBridge 来源参数，整文件模式不需要 |
| `sourceOSSParameters.fileExtensions` | List<String> | 文件后缀筛选 |
| `sourceFeiShuDocsParameters.appId` | String | 飞书应用 ID |
| `sourceFeiShuDocsParameters.appSecret` | String | 飞书应用密钥，更新时可省略 |
| `sourceFeiShuDocsParameters.knowledgeSpaceName` | String | 飞书知识空间名称 |
| `sourceFeiShuDocsParameters.loadMode` | String | 默认 `single`，单次导入 |

`KnowledgeBaseSourceRunOptions` 支持 `maximumTasks`、`errorsTolerance`、`retryStrategy`、`deadLetterQueue`、`batchWindow`、`businessOption`、`throttling`。其嵌套字段及类型见请求 DTO 源码（`KnowledgeBaseSourceRunOptions`），对应 EventBridge 公共运行配置。所有 Fun-AgentCore JSON 字段使用 DTO 中的 camelCase，调用层负责转换 RPC 参数和 PascalCase 嵌套字段。

#### 4.20.3 查询和结果

`ListKnowledgeBaseSourcesParam`：可选 `maxResults`（至少 1，对应上游 Limit）、`nextToken`、`namePrefix`。返回 `AgentCorePageResult<KnowledgeBaseSourceResult>`，继续按 nextToken 翻页。

创建返回 `CreateKnowledgeBaseSourceResult.eventStreamingARN`。查询/列表返回 `KnowledgeBaseSourceResult`，含 `eventStreamingName`、`description`、`source`、`sink`、`runOptions`、`filterPattern`、`status`、`detailedStatus`、`resourceGroupId`。`sink.sinkAgentCoreKnowledgeBaseParameters` 包含 `workspaceId`、`knowledgeBaseId`、`roleName`。详情响应设置 `Cache-Control: no-store`。

Update/Start/Pause/Delete 没有业务数据，客户端应允许 HTTP 200 空响应。状态查询使用来源详情；删除来源停止该来源管理，不等于删除已导入知识库的资产。资产删除使用 DeleteAsset。

## 5. 服务辅助和页面入口

下列 Controller 使用 `@Controller`，不自动添加 `/api` 前缀；不能将 CLI 下载地址写成 `/api/cli/...`。

| 方法 | 路径 | 用途和返回 |
|---|---|---|
| GET | `/health` | 存活探测，免登录，返回 JSON |
| GET | `/cli/install.sh` | 返回 CLI 安装脚本文本 |
| GET | `/cli/bin/{os}/{arch}` | 下载 CLI 二进制；支持 darwin/amd64、darwin/arm64、linux/amd64、linux/arm64、windows/amd64；未打包产物或平台不支持时为 404 |
| GET | `/cli/version` | 返回原始 JSON：`{"version":"..."}`，不使用业务信封 |
| GET | `/{filename:WW_.+\.txt}` | 企业微信可信域名验证文件；例如 `/WW_example.txt`，未上传时为 404 |
| GET | `/` | 重定向到 `/user/#/login`；源码中的空路径别名与根路径不重复计数 |
| GET | `/user` | 用户端入口 HTML |
| GET | `/user/` | 用户端入口 HTML |
| GET | `/admin` | 管理端入口 HTML；页面访问遵循管理员身份隔离规则 |
| GET | `/admin/` | 管理端入口 HTML；页面访问遵循管理员身份隔离规则 |

Springdoc 提供以下说明入口，不属于本仓库业务 Controller 的统计：

- Swagger UI：在后端 `application.yml` 中读取 `springdoc.swagger-ui.path`，以 GET 访问该路径。
- OpenAPI JSON：在后端 `application.yml` 中读取 `springdoc.api-docs.path`，在该路径前添加 `WebMvcConfig` 设置的 `/api` 前缀，以 GET 访问。

## 6. 契约与实现索引

以下使用类名及包内相对目录定位实现，可在 IDE 中按类名搜索。

- Controller 源码目录（包内 `controller/`）：方法、路径、参数位置和映射依据。
- 请求 DTO（包内 `dto/params/`） / 返回 DTO（包内 `dto/result/`）：表中同名类型的字段定义。`List<T>`、`PageResult<T>` 等为泛型结构，`T` 为对应资源 DTO。
- AgentCore 请求 DTO（包内 `dto/params/agentcore/`） / AgentCore 返回 DTO（包内 `dto/result/agentcore/`）：Fun-AgentCore 自有字段结构。
- `AgentCoreApiService`：公共 SDK 调用边界；聚合、授权、配额、知识库筛选和会话历史不能简单视为上游 API 透传。
- `AgentCoreKnowledgeBaseApi` / `KnowledgeBaseSourceApi`：使用自有 DTO 的知识库及来源调用边界；17 项知识库接口调用 AgentCore Java SDK 3.10.0 的对应方法，7 项来源接口调用 EventBridge OpenAPI SDK `eventbridge20200401:7.7.2` 的对应方法。
- `WebMvcConfig`、`SecurityConfig`、`TokenUtil`：统一前缀、角色和 Cookie 解析规则。
- `Response`、`ResponseWrapAdvice`：真实 JSON 信封与特殊响应处理。Springdoc 主要描述方法签名，不应仅凭某个 schema 推断统一包装或空响应行为。

### 6.1 知识库与来源实现

- 文件上传 Controller（`DeveloperKnowledgeBaseUploadController`） / 文件上传服务（`KnowledgeBaseFileUploadServiceImpl`）。

- 知识库 Controller（`DeveloperAgentCoreKnowledgeBaseController`） / 来源 Controller（`DeveloperKnowledgeBaseSourceController`） / 管理员目录（`AdminKnowledgeBaseController`）。
- 知识库请求 DTO（包内 `dto/params/agentcore/knowledgebase/`） / 结果 DTO（包内 `dto/result/agentcore/knowledgebase/`）。
- 来源请求 DTO（包内 `dto/params/agentcore/knowledgebasesource/`） / 结果 DTO（包内 `dto/result/agentcore/knowledgebasesource/`）。
- 知识库调用边界（`AgentCoreKnowledgeBaseApi`） / SDK 实现（`AgentCoreKnowledgeBaseSdkApi`）。
- 来源调用边界（`KnowledgeBaseSourceApi`） / SDK 实现（`KnowledgeBaseSourceSdkApi`）。

## 7. 接口与页面范围

本文按后端实际声明的接口列举能力。当前没有工作空间创建 API，工作空间由部署方通过平台准备，再由管理员分配访问权限。

部分接口仅供 API 调用方使用，例如 External Agent、代码包、ServiceEndpoint、设置和公告等。用户页面提供其中面向普通用户的功能，具体产品范围见[产品设计](PRODUCT_DESIGN.md)。
