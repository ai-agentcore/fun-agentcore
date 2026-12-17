# Fun-AgentCore API E2E

使用 JUnit 5 + OkHttp，通过 HTTP 调用真实 Fun-AgentCore 服务。
本模块不启动 Spring 测试上下文、不 mock SDK，也不包含浏览器或前后端联动 E2E。

## 覆盖范围

| 功能 | 当前覆盖 |
| --- | --- |
| 管理员 | 登录、Bearer/Cookie、当前管理员、初始化参数校验、退出、改密并恢复 |
| 认证设置 | 注册开关、SSO 配置读取/关闭/参数校验、企业微信/飞书/钉钉关闭配置 |
| 用户 | 创建、查询、查找、筛选分页、修改、启停及登录状态、批量创建、CSV 导入、删除、参数校验 |
| 用户组 | 创建、查询、查找、筛选分页、修改、删除、重复名称校验 |
| 工作空间授权 | 用户和用户组授权、继承与直接授权合并、资源分配和隔离 |
| 配额 | 系统默认、用户组默认和用户覆盖值、创建时初始化授权和配额 |
| 系统设置 | 版本、公告、邮件配置、数据库/云凭证配置读取、认证设置、按工作空间和 Agent 类型的高级预配置 |
| 资源目录 | 管理端与用户端的 13 类资源列表、工作空间列表、系统概览 |
| 管理员 API Key | 创建、查询、更新、删除和鉴权 |

测试按功能链路归组，使用参数化用例验证资源类型和授权模式。

资源列表覆盖：Agent 聚合、托管 Harness Agent、自定义镜像 Agent、External Agent、模型连接、模型、凭据、工具、知识库连接、原生知识库、Skill、记忆、调用端点。
默认管理组验证资源列表鉴权，以及资源创建的未登录、未授权、零配额拒绝，SELECTED 用户的详情、修改、删除拒绝。另覆盖知识库及 Skill 文件上传的本地拒绝，以及对话历史空结果、工作空间隔离、未登录和参数校验；均不向云端写入资源。
Agent 聚合另验证 SELECTED 用户看不到未分配的 Agent。原生知识库另验证 SELECTED 用户看不到未分配知识库及全库总数；有已有知识库时，查询文档、分片和来源列表并检查游标翻页，没有已有知识库时这些子列表用例明确报告 skipped。

不配置云凭证也能运行原生知识库的前置鉴权、用户/组资源授权回读、工作空间隔离、继承授权和创建配额测试。知识库使用 `knowledgeBaseIds` 授权，独立于知识库连接 MCP 的 `mcpServerIds`；`KnowledgeBase` 配额与其他资源类型一样按创建数计算。

授权和配额使用仅存于 Fun-AgentCore 的虚构工作空间/资源标识，不向 AgentCore 写入资源。
覆盖用户/用户组的 Workspace 全量替换、名称省略、ALL/SELECTED、继承与直接授权合并、资源清空、Workspace 隔离；
配额覆盖系统默认 → 用户组 → 用户覆盖、0/-1、非法值、只允许管理员修改、分配资源不占创建配额。

CSV 异步导入覆盖中文表头/组名自动创建与复用、英文组 ID 三列/四列、初始密码登录、BOM/引号、逐项失败、非法表头和不支持的用户空间列拒绝。验证新建组不自动获得工作空间授权，已有组权限继续继承；使用真实 multipart 上传并轮询任务终态。

## 一键运行本地管理 API 测试

需要 Docker、JDK 17 或兼容 JDK、Maven。容器使用 `mariadb:10.11`。

```bash
bash ./*-e2e-cases/run-local.sh
```

以上命令从仓库根目录执行。脚本中的 CLI 联动开关设为 `true` 时，还会执行现有 CLI 真实 HTTP 集成测试，额外需要 Go 1.24+；开关的环境变量名称见 `run-local.sh` 中 CLI 调用前的条件判断。

脚本在临时目录构建后端，启动独立数据库容器和随机端口后端，运行管理类测试及独立的凭证配置测试，退出时停止它们。
可选的 CLI 集成测试在管理测试之后、dummy 凭证写入之前运行，使用同一个临时后端，仅操作本地测试用户/组、授权及配额，并验证知识库前置鉴权。
不会重打包或重启本机 8080/8082 服务，也不会修改它们的数据库。临时目录保留构建和后端日志；测试报告位于 `target/failsafe-reports`。

## 针对自行启动的测试环境

普通 `mvn test/verify` 不运行 HTTP E2E。显式开启：

```bash
# 先按下表配置目标后端和管理员环境变量
mvn -f ./*-e2e-cases/pom.xml -Pe2e verify
```

目标后端和管理员的环境变量名称见测试模块 `E2eConfig.java`，云写入夹具路径的环境变量名称见 `CloudWriteTestBase.java`。按以下配置项设置对应变量：

| 配置项 / 源码字段 | 值与用途 |
|---|---|
| 目标后端 / `apiBase` | 必填，如 `http://127.0.0.1:8092`；也可使用以 `/api` 结尾的地址，不含页面 hash |
| 管理员用户名 / `adminUsername` | 默认 `admin`；与后端 `ADMIN_NAME` 一致 |
| 管理员密码 / `adminPassword` | 与后端 `ADMIN_SECRET` 一致 |
| 云端工作空间 / `cloudWorkspaceId` | 运行云只读、云写入组时填写测试账号已有的工作空间 ID |
| 云写入夹具文件 | 运行云写入组时设置为 `cloud-fixtures.local.json` 的绝对路径 |

**管理类测试必须使用可丢弃的独立数据库。** 测试会创建/清理带 `e2e-` 标识的用户和用户组，修改管理员密码后恢复，切换注册开关后恢复。
空库先通过 API 建立 `e2e-system-default` 默认用户组；默认用户组不允许删除，会作为测试环境基线保留到数据库销毁。
邮件、禁用的 SSO/社交认证和高级预配置使用测试值；空初始配置并不都支持通过 API 还原，因此不能指向日常手动使用或生产数据库。
管理员原密码需满足改密接口的强度要求，以便测试结束后恢复。用例不发送实际邮件，不连接外部 IdP。

协议细节按当前服务验证：管理员退出登录为 HTTP 200 空响应；部分 `/admins` 路径在未认证/Key 失效时由方法鉴权拒绝，异常处理器返回 HTTP 500 和 `INTERNAL_ERROR`。
用例同时核验“**不允许访问**”拒绝文案，不把任意 500 当作通过。

凭证保存的正向测试独立运行，要求数据库尚无凭证，保存的是 dummy AK/SK 和显式 UID，不调用 STS：

```bash
mvn -f ./*-e2e-cases/pom.xml -Pe2e-isolated-settings verify
```

此用例有意留下 dummy 凭证，只能用于可丢弃环境；不在默认管理测试或云读取测试中执行。

## 真实云资源列表

给独立测试后端配置可读 AgentCore 的 AK/SK、地域、必要的 endpoint；配置方式与正常服务一致。
再指定该账号已有的工作空间：

```bash
# 先配置上表中的云端工作空间环境变量
mvn -f ./*-e2e-cases/pom.xml -Pe2e-cloud verify
```

`e2e-cloud` 运行云目录及资源详情只读用例，不执行系统设置写入；会创建、授权并清理测试后端本地的用户和用户组。
没有工作空间配置时明确报告 skipped，不能视为云接口验证通过；配置后云接口报错会使测试失败。
顶层资源空列表属于合法结果，不要求账号预先具有某类资源；资源详情在目录存在该类型资源时验证，否则明确报告 skipped。知识库文档、分片和来源列表用例使用当前工作空间中的第一个已有原生知识库；不存在时报告 skipped，不创建云资源。不会替换已有云凭证，不执行云资源写入。

## 云端写入与完整资源链路

`e2e-cloud-write` 分组验证云端写入链路；默认 `run-local.sh` 和 `-Pe2e` 不会执行它。该分组通过真实 Fun-AgentCore HTTP、正式 SDK、OSS 和 AG-UI 端点验证链路，不 mock SDK，也不启动浏览器。

| 测试 | 验证内容 |
| --- | --- |
| `ResourceLifecycleE2ETest` | ManagedAgent、CustomAgent、ExternalAgent、模型连接、模型、凭据、MCP、记忆空间的创建、详情、更新回读、删除目录确认；创建额度增加和删除后回收；跨用户/工作空间拒绝 |
| `KnowledgeBaseLifecycleE2ETest` | 创建和修改知识库；后端 multipart 上传、同 token 重放；申请签名地址→真实 PUT→确认上传；等待加工完成、文档/分片读取、下载字节校验、关键词检索、文档启停、单分片及批量启停、正文编辑发布、文档和知识库删除 |
| `SkillLifecycleE2ETest` | 真实 ZIP 上传、预检、确认导入、上传不同正文后覆盖并回读、版本内容、额度；HEAD / VERSIONED 分模式验证：HEAD 常驻草稿不可删，VERSIONED 草稿删除不影响已发布版本；另含提交、撤回、重新提交、发布及删除 Skill |
| `MemoryLifecycleE2ETest` | 创建记忆空间、开启 MCP、异步提取任务、记录列表/详情/修改/检索/删除，清理 MCP 和记忆空间 |
| `KnowledgeBaseSourceLifecycleE2ETest` | OSS 和飞书来源的创建、详情、列表、修改回读、启动、暂停、删除；先清理来源再清理测试知识库 |
| `ConversationLifecycleE2ETest` | 真实 AG-UI 两轮事件流、终态校验、历史持久化/列表/Agent 汇总、用户和工作空间隔离、可控持续输出 Agent 的停止标记及短时限终态验证 |

### 准备与运行

1. 指向使用可丢弃独立数据库的测试后端，配置可访问测试工作空间的真实云凭证。不要使用手动体验的 8080/8082 数据库。测试只通过 HTTP 建立、清理本地用户和用户组，不能通过现有 API 删除会话历史，测试后销毁独立数据库。
2. 复制测试模块中的 `cloud-fixtures.example.json` 为 `cloud-fixtures.local.json`，填写实际可用的模型连接、镜像、凭据和远程 MCP 参数。示例文件是结构模板，所有尖括号占位值均须替换；`create`、`update` 使用当前 Fun-AgentCore 请求 DTO。部署前提、角色及真实依赖必须预先准备。该本地文件已加入 `.gitignore`，不得提交真实密钥。
3. 每类资源的 `readyStatuses` 填写平台实际成功就绪状态；没有 `status` 字段的资源使用 `[""]`。`expectedAfterUpdate` 是非空的 JSON Pointer→期望值映射，必须验证真实修改字段，不能只断言 PATCH/PUT 已受理。`memory.task.completedStatus` 及来源的启动/暂停状态也使用平台实际契约值。
4. 资源显示名称及记忆空间名称必须使用 `{{name}}`，由测试替换为随机 `e2e-` 名称。模型的 `modelName` 使用提供商实际模型名称，测试会先新建一个测试模型连接，再将该连接 ID 注入模型请求，避免修改已有连接的模型目录；支持 `{{workspaceId}}`，来源配置另支持 `{{knowledgeBaseId}}`。已有依赖只被引用，不纳入删除清单。OSS/飞书使用专门的纯测试内容来源，启动会导入和处理内容。
5. `chat.target.agentId` 指向可通过公网 AG-UI 调用的测试 Agent，用于两轮对话和历史；`promptVariables` 可按需填写。停止用例单独使用 `chat.stopTarget.agentId`，该 Agent 必须运行下述可控夹具；`stopTimeoutSeconds` 为停止请求受理后等待停止标记和终态的时限，默认 10 秒。SSE 允许超过 10 秒的事件间隔，由 `timeoutSeconds` 控制总调用时限；退出或失败时会取消底层 HTTP Call。测试不会删除这两个已有 Agent。

两类 Agent 的示例已包含创建必填的 `runtime`，默认使用 `INTERACTIVE` 规格和 `DISABLED` 会话策略，与创建页面默认值一致。自定义镜像示例还包含 `artifact.container.type=custom` 和容器端口 `8080`；请按实际镜像监听端口调整 `artifact.port`。这些字段由测试请求显式提交。

```bash
# 先配置上表中的目标后端、管理员、云端工作空间和云写入夹具环境变量
mvn -f ./*-e2e-cases/pom.xml -Pe2e-cloud-write verify

# 也可单独选择链路，避免执行其他云写入
mvn -f ./*-e2e-cases/pom.xml -Pe2e-cloud-write -Dit.test=SkillLifecycleE2ETest verify
```

云写入用例显式开启后，缺少工作空间或所选链路必需的 fixture 会失败，不会跳过并伪报通过。读取、上传、处理、清理的下游错误会让测试失败并保留原始错误信息。异步操作按 `timeoutSeconds` 轮询；Skill 必须获得版本状态、知识库文件必须加工完成、对话必须收到 `RUN_FINISHED`，不能只检查请求受理。

测试按反向顺序清理本次创建的资源，并等待目录不再包含该资源；子资源清理失败时停止删除父资源，报告原始错误和待清理标识。目录消失只能证明平台控制面已隐藏资源，不代表底层异步物理清理已结束。默认用例和 CLI 测试不受此分组影响。测试代码编译通过或默认管理组通过，都不能视为云写入链路已验证；运行时以 `target/failsafe-reports/cloud-write` 的结果为准。

## 可控 AG-UI 测试 Agent

测试模块中的 `fixtures/agui-agent` 提供纯 Python 标准库服务，无模型、密钥和外部网络依赖。普通请求直接返回测试文本；收到夹具定义的等待停止指令时持续输出 `tick`，只有相同 `threadId + runId` 的 `/agui/stop` 到达才输出夹具定义的停止标记和 `RUN_FINISHED`。没有收到停止请求则报 `Fixture.StopTimeout`，不会自然完成并伪造停止成功。指令与标记的具体值见该夹具的 `server.py` 和生命周期测试实现。

在仓库根目录构建镜像，上传到测试账号可用的企业镜像仓库，并创建一个测试自定义 Agent：监听端口 `8080`，健康检查 `/health`，AG-UI 路径 `/agui`。把其 ID 填入 `chat.stopTarget.agentId`；也可将同一 ID 用于 `chat.target.agentId`，让两轮对话测试不依赖模型生成。

```bash
docker build -t registry.example.com/team/test-agent:e2e ./*-e2e-cases/fixtures/agui-agent
# 本地验证夹具（不使用数据库或云端）
(cd ./*-e2e-cases/fixtures/agui-agent && python3 -m unittest -v test_server.py)
```

## 本地断言回归

`mvn -f ./*-e2e-cases/pom.xml test` 会运行配置及断言回归，不运行云端 E2E。`CloudFixturesExampleTest` 校验 Agent 示例的必填运行配置，以及自定义镜像的制品配置、端口和镜像来源。`LifecycleAssertionsRegressionTest` 用本地响应验证 HEAD/VERSIONED 两种 Skill 契约，并故意让覆盖或批量启用不生效，确认原生命周期用例能报错。`AguiStreamRegressionTest` 使用真实 loopback HTTP 验证 11 秒事件静默、配置总超时、主动断连、停止成功及停止空操作。它们验证测试断言本身，不代替真实云端执行结果。

## 不覆盖

- 浏览器/页面、前后端联动 E2E；CLI 的测试保留在 CLI 模块，`run-local.sh` 可选择顺序运行其现有集成用例。
- SMTP 实际投递、SSO/社交认证外部授权跳转、注册验证码收发。

这些是测试边界；默认管理组、云只读组和云写入组分别报告结果。
