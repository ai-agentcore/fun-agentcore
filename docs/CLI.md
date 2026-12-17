# Fun-AgentCore CLI (`fun`)

独立的 Go 命令行客户端，通过 Fun-AgentCore HTTP API 工作，不直接调用 AgentCore SDK。
命令中的工作空间、资源标识和 JSON 请求体使用当前 Fun-AgentCore API 契约。

## 构建与验证

需要 Go 1.24 或更新版本。以下构建命令从仓库根目录执行，进入 CLI 模块后运行校验与构建。

```bash
cd ./*-cli
go test ./...
go build -o fun .
# 发布包：macOS arm64/amd64、Linux arm64/amd64、Windows amd64
make cross
```

测试通过真实 Cobra 命令树和 HTTP 客户端验证请求方法、路径、鉴权、查询参数、请求体及 DTO 输出；HTTP 服务使用 httptest，不创建或删除真实云资源。

另外提供显式开启的真实 API 集成验证。必须指向使用可丢弃独立数据库的测试后端，会通过 CLI 创建并清理本地用户和用户组：

```bash
# 先按下表及 cmd/live_integration_test.go 配置测试环境变量
go test -tags integration ./cmd -run '^TestLiveCLI$' -v
```

测试环境变量的实际名称见 CLI 模块 `cmd/live_integration_test.go` 中 `TestLiveCLI` 的读取定义：

| 设置 | 填写内容 |
|---|---|
| 测试服务根地址 | 可丢弃测试后端，如 `http://127.0.0.1:8092` |
| 管理员密码 | 该测试后端的管理员密码 |
| 管理员用户名 | 默认 `admin`，可另行指定 |
| 云端只读开关 | `true` 时读取云资源，其他情况不启用 |

启用云端只读开关后可进一步检查真实云资源列表、原生知识库目录和已有 Agent 详情。存在原生知识库时，还会检查文档、分片、来源列表；后端需已配置 SDK 凭证，并且账号中已有工作空间。
云侧仅做读取，创建、授权、配额和删除只针对测试后端的本地数据。无云配置时不要开启该项。

## 登录与工作空间

```bash
fun login --endpoint https://fun-agentcore.example.com
fun login --endpoint https://fun-agentcore.example.com --role admin
fun whoami
fun whoami -o json

# 普通用户：查看获授权的工作空间并选择默认值
fun workspace list
fun workspace use ws-xxxx
fun agent list
fun agent list -w ws-other
```

`login` 支持 `--account`、`--password`，省略时交互输入；普通用户使用邮箱，管理员使用用户名。
凭证保存在 `~/.config/fun/config.yaml`，权限为 `0600`；支持 `XDG_CONFIG_HOME` 设置独立配置目录。
配置保存 `endpoint`、`role`、`token`、`workspace`。登录时从对应角色的 Cookie 读取 token，后续使用 Bearer 鉴权。
`whoami` 按角色调用 `/developer/account` 或 `/admins`。

`workspace list/use` 用于查询授权和本地选择，不创建云工作空间。
每次资源操作只针对一个工作空间，使用 `-w/--workspace` 或已保存的默认值。

## 命令概览

| 命令 | 用途 |
| --- | --- |
| `login`、`whoami` | 登录并查询当前用户或管理员身份 |
| `workspace list/use` | 查询获授权工作空间，设置本地默认工作空间 |
| `agent list/get/create/update/delete` | 列表聚合三类 Agent，其余操作通过必填 `--type` 选择资源类型 |
| `tool list/get/create/update/delete` | 管理 MCP 工具；`mcp` 是 `tool` 的别名 |
| `knowledge-base ...` | 管理原生知识库、文档、分片和来源，使用知识库 ID 和 Fun-AgentCore DTO |
| `memory list/get/create/delete/items` | 管理记忆空间和记忆项 |
| `resource ...` | 查询当前工作空间中的可用资源目录，子命令见下文 |
| `admin user list/get/create/delete/enable/disable/basic` | 管理用户 |
| `admin usergroup list/get/create/delete/basic` | 管理用户组 |
| `admin user/usergroup workspaces/resources/quota` | 查询用户或用户组的工作空间授权、资源分配和配额；对应的 `*-set` 命令用于修改 |
| `api <METHOD> <path>` | 调用当前服务的任意 API，包括知识库连接等专用命令未覆盖的接口 |

创建、更新等 JSON 请求体按对应 Fun-AgentCore DTO 提交，完整路径与 DTO 见[当前 API 列表](API_REFERENCE.md)。

## Agent

```bash
fun agent list
fun agent get agent-id --type managed
fun agent create --type managed --file managed-agent.json
fun agent create --type custom --file custom-agent.json
fun agent update agent-id --type managed --file update-agent.json
fun agent delete agent-id --type custom
```

`--type` 接受 `managed/custom/external`，也接受完整类型名 `ManagedAgent/CustomAgent/ExternalAgent`。
创建/修改请求体直接使用对应 Fun-AgentCore DTO：例如 `CreateManagedAgentParam`、`CreateCustomAgentParam`，不把 CLI 的 `--type` 塞入 JSON。
创建用 POST，修改用 PATCH。也可使用按类型分组的命令，如 `agent managed create`、`agent custom get`。

## 工具、Skill、记忆

```bash
fun tool list
fun tool get mcp-id
fun tool create --file tool.json
fun tool update mcp-id --file update-tool.json
fun tool delete mcp-id
fun mcp list                         # tool 的别名

fun skill list --query pageNo=1 --query pageSize=20
fun skill get skill-name
fun skill create --file skill-draft.json
fun skill delete skill-name
fun skill version skill-name version

fun memory list
fun memory get memory-name
fun memory create --file memory.json
fun memory delete memory-name
fun memory items memory-name --query maxResults=20

```

扩展命令还包括模型连接、模型、凭据、调用端点、ACR、代码包，以及记忆项增改查删和搜索等，均通过 Fun-AgentCore 后端 API 操作。

## 原生知识库

`knowledge-base` 覆盖 17 项知识库/内容 API 和 7 项飞书/OSS 来源 API；`admin knowledge-base list` 对应管理员知识库目录。普通用户命令基于 `-w` 或已保存的工作空间；管理端目录显式指定工作空间 ID。

```bash
fun knowledge-base list --query maxResults=20
fun knowledge-base list --query maxResults=20 --query nextToken='<上一页游标>'
fun knowledge-base get kb-id
fun knowledge-base create --file knowledge-base.json --query clientToken=create-token
fun knowledge-base update kb-id --data '{"description":null}' --query clientToken=update-token
fun knowledge-base delete kb-id
fun admin knowledge-base list ws-id --query maxResults=20

fun knowledge-base asset begin-upload kb-id --file upload.json --query clientToken=upload-token
fun knowledge-base asset complete-upload kb-id asset-id --data '{"uploadId":"upload-id"}'
fun knowledge-base asset list kb-id --query fileNamePrefix=说明 --query maxResults=20
fun knowledge-base asset get kb-id asset-id
fun knowledge-base asset update kb-id asset-id --data '{"enabled":false}'
fun knowledge-base asset delete kb-id asset-id
fun knowledge-base asset download-url kb-id asset-id

fun knowledge-base chunk list kb-id --query assetId=asset-id --query enabled=false
fun knowledge-base chunk get kb-id asset-id 1
fun knowledge-base chunk update kb-id asset-id 1 --file chunk.json --query clientToken=edit-token
fun knowledge-base chunk update-batch kb-id asset-id --file chunks.json
fun knowledge-base search kb-id --data '{"query":"如何使用","topK":5}'

fun knowledge-base source list kb-id --query maxResults=20
fun knowledge-base source get kb-id source-name
fun knowledge-base source create kb-id --file source.json
fun knowledge-base source update kb-id source-name --file source-update.json
fun knowledge-base source start kb-id source-name
fun knowledge-base source pause kb-id source-name
fun knowledge-base source delete kb-id source-name
```

知识库删除按返回状态显示：`Deleted` 为已删除，`Deleting` 为删除处理中，`DeleteFailed` 显示删除失败和原始 `lastError`，并以退出码 1 结束。`-o json` 始终在标准输出保留完整返回 DTO；失败的原始 `lastError` 输出到标准错误，退出码仍为 1。

先创建知识库，再通过 `asset begin-upload` 申请上传地址；例如 `upload.json` 为 `{"fileName":"说明.txt","contentType":"text/plain"}`。按结果中的 `uploadUrl` 和 `headers` 将文件 PUT 到 OSS，随后把同次返回的 `assetId`、`uploadId` 传给 `asset complete-upload`。通过 `asset get/list` 查询加工状态。CLI 不自动上传、轮询或启动来源。

编辑分片时，`chunkToken` 必须来自最新查询结果；修改正文还需 `--query clientToken=...`。批量启停通过 `{"chunks":[{"chunkSeq":1,"chunkToken":"查询所得值","enabled":false}]}` 提交，检查结果中的 `chunkUpdate.results` 和 `chunkUpdate.failedCount`。文件、分片、来源的请求/响应均使用 [API 清单的知识库章节](API_REFERENCE.md#knowledge-base-api-details)中的 Fun-AgentCore DTO。

飞书/OSS 来源在已有知识库下创建，再显式执行 `source start`。来源请求中的执行角色与连接配置按对应 API 的 DTO 提交。

## 可用资源目录

以下命令都是只读，作用于当前选择的工作空间。

```text
fun resource models
fun resource model-connections
fun resource tools
fun resource credentials
fun resource memory-collections
fun resource agent-runtimes
fun resource knowledge-bases
fun resource skills
fun resource service-endpoints
```

`resource knowledge-bases` 查询知识库连接 MCP（`/knowledge-base-connections`）；`knowledge-base list` 查询原生知识库（`/knowledge-bases`）。两者是不同的资源。

`resource agent-runtimes` 对接 `/agents` 三类 Agent 聚合列表，返回当前 Agent 摘要 DTO。
Skill 列表使用 `pageNo/pageSize`，其他多数目录使用 `maxResults/nextToken`；列表命令按 API 返回一页，Agent 聚合接口本身返回全量。
`-o json` 保留完整返回 DTO 和分页字段；表格模式兼容 `items` 和 Skill 的 `pageItems`。

## 管理命令

```bash
fun admin user list
fun admin user create --file user.json
fun admin user get user-id
fun admin user basic user-id --data '{"username":"new-name"}'
fun admin user enable user-id
fun admin user disable user-id
fun admin user delete user-id

fun admin usergroup list
fun admin usergroup create --file group.json
fun admin usergroup basic group-id --data '{"name":"new-name"}'
fun admin usergroup delete group-id
```

批量创建、工作空间授权、资源授权及创建配额命令：

```bash
fun admin user batch --file users.json
fun admin user workspaces user-id
fun admin user workspaces-set user-id --file workspace-grants.json
fun admin user resources user-id --query workspaceId=ws-xxxx
fun admin user resources-set user-id --file resource-grants.json
fun admin user quota user-id ws-xxxx
fun admin user quota-set user-id ws-xxxx --file quota.json

# 用户组具有相同的 workspaces/workspaces-set/resources/resources-set/quota/quota-set 命令
fun admin usergroup workspaces-set group-id --file workspace-grants.json
```

用户和用户组的创建参数可包含初始授权和配额；`basic` 仅更新基本信息。
所有请求体以当前 Fun-AgentCore API DTO 为准。

## 通用参数与 API

- `-o/--output`：`table`（默认）或 `json`。
- `-w/--workspace`：覆盖默认工作空间。
- 列表使用可重复的 `--query key=value`。
- 创建、修改等使用 `--data '<JSON>'` 或 `--file body.json`，支持 `--query` 传递如 `clientToken` 等 API 查询参数。
- endpoint 可填写服务根地址或 `/api` 根地址，CLI 只补一次 `/api`。

```bash
fun api GET /developer/workspaces
fun api GET /api/developer/workspaces/ws-xxxx/models --query maxResults=20
fun api PUT /manage/users/user-id/workspaces --file workspace-grants.json
```

通用 API 支持成功空响应，例如管理员退出登录。
没有专用命令的 API 可通过 `fun api` 调用，包括对话和会话历史接口。

## 验证范围

- 命令和 HTTP 客户端测试覆盖命令、资源目录、角色登录、查询参数、请求体及 DTO 输出。
- 原生知识库的 25 个 API 均有独立命令契约测试，验证默认工作空间、`-w` 覆盖、鉴权、游标、幂等参数，以及 null/false 值和分片失败结果的保留。
- 实际后端集成测试默认只写本地测试用户、用户组、授权和配额，包含知识库前置鉴权；开启云列表验证后才读取云目录。
- 云资源创建、修改、删除仅验证 CLI 请求契约，不在集成用例中执行真实云写入。

本地 HTTP E2E 脚本支持顺序运行 CLI 集成测试；按 [E2E 说明](E2E.md#一键运行本地管理-api-测试)启用脚本定义的 CLI 开关，再从仓库根目录运行。它使用独立数据库，不影响本机 8080/8082 服务。
