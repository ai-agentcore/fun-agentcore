# Fun-AgentCore

基于阿里云 AgentCore 的 Agent 应用平台，让团队成员通过 Web 创建和使用 Agent，管理工具、Skill、知识库和记忆。管理员统一管理用户、工作空间授权和资源创建配额。

[AgentCore 官网](https://www.aliyun.com/product/agentcore) · [官方文档](https://help.aliyun.com/zh/agentcore/) · [部署指南](docs/DEPLOYMENT.md) · [API 参考](docs/API_REFERENCE.md)

## 从这里开始

| 你想做什么 | 入口 |
|---|---|
| 从源码启动 Fun-AgentCore | [快速开始](#快速开始) |
| 部署和托管团队服务 | [部署指南](docs/DEPLOYMENT.md) |
| 创建 Agent、接入工具和知识库 | [功能与使用方式](docs/PRODUCT_DESIGN.md#3-用户端功能) |
| 使用命令行管理资源 | [CLI 使用说明](docs/CLI.md) |
| 通过 API 集成 Fun-AgentCore | [API 路径、鉴权和 DTO](docs/API_REFERENCE.md) |
| 开发和运行测试 | [本地开发与校验](docs/DEPLOYMENT.md#10-本地开发与校验)、[HTTP E2E](docs/E2E.md) |

## 功能

- **Agent**：通过托管 Harness 创建 Agent，配置模型、提示词变量、工具和 Skill；也可使用自定义容器镜像部署 Agent。
- **对话与历史**：流式对话、停止生成、继续会话，持久保存对话历史。
- **工具与 Skill**：管理 MCP 工具，在线编辑和发布 Skill，或通过 ZIP 导入。
- **知识库**：上传文档、导入 OSS 和飞书来源，管理文档与分片并测试检索；也可通过知识库连接接入已有百炼、OTS 知识库。
- **记忆**：创建记忆空间、管理和搜索记忆项，启用记忆 MCP 供 Agent 使用。
- **团队管理**：管理用户和用户组，按工作空间分配资源权限与创建配额。
- **API 与 CLI**：通过 HTTP API 和 `fun` 命令行访问资源与管理功能。

每次资源操作都基于一个工作空间。云资源由 AgentCore 管理；Fun-AgentCore 在自己的数据库中保存账号、授权、配额、系统配置和对话历史。

## 快速开始

### 1. 准备环境

| 环境 | 要求 |
|---|---|
| 源码构建 | JDK 17 或 21、Maven、Node.js、pnpm、Go 1.24 工具链、Make |
| 数据库 | 独立的 MariaDB / MySQL 数据库及可执行建表、结构变更的账号 |
| 云端资源 | 已开通 AgentCore，在所选地域准备工作空间；托管 Harness 还需模型连接和模型 |

数据库创建语句见 [准备独立数据库](docs/DEPLOYMENT.md#3-准备独立数据库)。应用启动时自动执行数据库迁移，无需手动导入表结构。

### 2. 构建

在仓库根目录执行：

```bash
mvn -B clean package
```

完整构建会执行后端测试，构建用户端、管理端和 CLI，并生成包含这些资源的可执行 JAR。部署机器运行 JAR 时只需 Java 运行时。

### 3. 启动

在当前终端设置以下环境变量，将 `REPLACE_WITH_...` 替换为实际值：

```bash
export DB_HOST=127.0.0.1
export DB_PORT=3306
export DB_NAME=fun_agentcore
export DB_USERNAME=fun_agentcore
export DB_PASSWORD='REPLACE_WITH_DB_PASSWORD'
export JWT_SECRET='REPLACE_WITH_RANDOM_JWT_SECRET'
export JWT_EXPIRATION=24h
export REGION_ID=cn-hangzhou
export ADMIN_NAME=admin
export ADMIN_SECRET='REPLACE_WITH_ADMIN_PASSWORD'
export APP_CREDENTIAL_ENCRYPTION_KEY='REPLACE_WITH_BASE64_KEY'
export SERVER_PORT=8082

java -jar ./*-server/target/*-SNAPSHOT.jar
```

`JWT_SECRET` 可用 `openssl rand -hex 32` 生成，`APP_CREDENTIAL_ENCRYPTION_KEY` 可用 `openssl rand -base64 32` 生成。将配置保存在部署环境中，后续重启继续使用；各配置项的用途见 [运行配置](docs/DEPLOYMENT.md#4-配置运行环境)。

服务启动后检查：

```bash
curl --fail http://127.0.0.1:8082/health
```

| 入口 | 本地地址 |
|---|---|
| 用户端 | <http://127.0.0.1:8082/user/> |
| 管理端 | <http://127.0.0.1:8082/admin/> |

Swagger UI 的入口见后端 `application.yml` 中的 `springdoc.swagger-ui.path`；OpenAPI JSON 使用 `/api` 加上 `springdoc.api-docs.path` 配置的路径。

两个 Web 页面由同一个后端服务提供，无需单独启动前端。Docker 部署、systemd 托管和升级步骤见 [部署指南](docs/DEPLOYMENT.md)。

### 4. 首次使用

1. 使用 `ADMIN_NAME` 和 `ADMIN_SECRET` 登录管理端，在“系统设置”保存云账号 AK/SK、账号 UID 及需要时的 STS Token。
2. 创建用户和用户组，分配工作空间权限，再设置全部资源或指定资源的访问范围，以及资源创建配额。新数据库的系统默认创建配额为 `0`。
3. 用户登录用户端，选择获授权的工作空间，从广场查看 Agent 和模型连接，或创建自己的 Agent。
4. 创建托管 Harness 时选择模型连接及模型，按需添加工具、Skill、知识库连接和记忆；自定义 Agent 使用容器镜像。运行就绪后即可发起对话。

工作空间、默认执行角色及知识库来源授权的准备方式见 [首次使用配置](docs/DEPLOYMENT.md#7-首次使用配置)。管理员在 AgentCore 准备工作空间，Fun-AgentCore 负责分配访问权限。

## 命令行

CLI 通过 Fun-AgentCore API 管理资源，使用与 Web 相同的账号和工作空间权限：

```bash
fun login --endpoint http://127.0.0.1:8082
fun workspace list
fun workspace use ws-xxxx
fun agent list
```

CLI 构建、管理员登录和完整命令见 [CLI 使用说明](docs/CLI.md)。

## 项目结构

下表使用目录匹配模式表示模块位置；构建和启动示例中的通配符匹配仓库内对应的实际目录。

| 目录 | 内容 |
|---|---|
| `*-server/` | Java / Spring Boot 后端、资源 API、对话代理和数据库迁移 |
| `*-web/*-frontend/` | 用户端 Web |
| `*-web/*-admin/` | 管理端 Web |
| `*-cli/` | Go 命令行客户端 |
| `*-e2e-cases/` | HTTP API E2E 测试 |
| `docs/` | 部署指南、产品设计和 API 参考 |

## 文档

- [部署指南](docs/DEPLOYMENT.md)：环境准备、JAR / Docker 部署、配置、升级与本地开发。
- [产品设计](docs/PRODUCT_DESIGN.md)：用户端、管理端功能及工作空间、授权和配额模型。
- [API 参考](docs/API_REFERENCE.md)：全部后端接口、鉴权、请求与响应 DTO，以及知识库和记忆的调用流程。
- [CLI 使用说明](docs/CLI.md)：安装构建、登录、资源操作和管理命令。
- [HTTP E2E](docs/E2E.md)：管理接口、资源列表及资源生命周期测试。

## 许可证

本项目采用 [Apache License 2.0](LICENSE)。
