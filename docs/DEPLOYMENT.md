# Fun-AgentCore 部署指南

本文介绍源码构建、数据库准备、运行配置、JAR 与 Docker 部署，以及首次配置、升级和本地开发。除特别说明外，命令均在仓库根目录执行。

产品介绍与快速开始见 [README](../README.md)，功能范围见 [产品设计](PRODUCT_DESIGN.md)，接口及 DTO 见 [API 参考](API_REFERENCE.md)。

## 1. 部署方式与依赖

本文以服务端口 `8082` 为例，提供 JAR 和 Docker 两种部署方式。完整构建会把用户端、管理端和 CLI 下载文件打入同一个 JAR；部署机器无需另外启动前端服务。

```text
浏览器 / CLI → Fun-AgentCore（页面、API、对话代理）→ AgentCore 及相关云服务
                         ↓
                  独立 MariaDB / MySQL
```

| 环节 | 依赖 |
|---|---|
| 从源码构建 | JDK 17、Maven、Node.js、pnpm、Make、Go 1.24 或支持自动获取该版本的 Go 工具链 |
| JAR 运行 | JDK 17；也可使用 JDK 21，本文构建与运行示例采用 17 |
| 容器运行 | Docker；仓库 Dockerfile 使用 Java 17 运行时 |
| 数据库 | 独立 MariaDB / MySQL 数据库；本地 HTTP E2E 使用 MariaDB 10.11 |
| 云端资源 | 已开通的 AgentCore、对应地域的工作空间，以及所用模型、镜像或外部知识库等资源 |

构建环境需要能够访问 Maven、pnpm 和 Go 依赖源；运行环境需要能够连接数据库、AgentCore 及所用云服务。高级配置目录查询还会访问 SLS、OSS、VPC/ECS、NAS 等相关服务。

如果本机安装了多个 JDK，构建前在当前终端设置 `JAVA_HOME`，无需修改 shell 配置文件。例如 macOS：

```bash
export JAVA_HOME="$(/usr/libexec/java_home -v 17)"
export PATH="$JAVA_HOME/bin:$PATH"
```

## 2. 构建部署包

在仓库根目录执行：

```bash
mvn -B clean package
```

示例中的 `*-server` 匹配后端模块目录，`*-SNAPSHOT.jar` 匹配生成的可执行 JAR。

该命令执行后端测试，并自动安装、构建两个前端，交叉编译五个平台的 CLI，然后生成可执行包：

```text
./*-server/target/*-SNAPSHOT.jar
```

运行环境只需要该 JAR，不需要源码、Node.js、pnpm 或 Go。`-DskipFrontend=true` 和 `-DskipCli=true` 只适用于已有对应构建产物的增量构建；全新部署按上面的完整命令执行。

## 3. 准备独立数据库

使用数据库管理员连接目标 MariaDB / MySQL，执行以下 SQL，并替换数据库密码：

```sql
CREATE DATABASE IF NOT EXISTS fun_agentcore
  CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER IF NOT EXISTS 'fun_agentcore'@'%'
  IDENTIFIED BY 'REPLACE_WITH_DB_PASSWORD';
GRANT ALL PRIVILEGES ON fun_agentcore.* TO 'fun_agentcore'@'%';
```

数据库账号需要在该库内执行建表和结构变更。应用启动时由 Flyway 自动建表、执行后续迁移，无需手动导入 SQL。为 Fun-AgentCore 准备独立数据库，用于保存账号、授权、配额、配置及会话记录。

本机开发也可使用 `scripts/init-local-db.sh`，它通过本地 root 账号创建开发数据库和固定开发账号；正式部署使用本节自行准备的配置。

## 4. 配置运行环境

将运行配置保存到部署机器的 `/etc/fun-agentcore/runtime.env`。先创建目录并编辑文件：

```bash
sudo install -d -m 755 /etc/fun-agentcore
sudoedit /etc/fun-agentcore/runtime.env
sudo chmod 600 /etc/fun-agentcore/runtime.env
```

文件内容如下，占位值需要替换。配置文件放在仓库外，不随代码提交。示例采用无空格、引号和 `$` 的配置值，可供下文 JAR 和 Docker 两种方式加载。

```dotenv
SERVER_PORT=8082
DB_HOST=REPLACE_WITH_DATABASE_HOST
DB_PORT=3306
DB_NAME=fun_agentcore
DB_USERNAME=fun_agentcore
DB_PASSWORD=REPLACE_WITH_DB_PASSWORD
JWT_SECRET=REPLACE_WITH_RANDOM_JWT_SECRET
JWT_EXPIRATION=24h
REGION_ID=cn-hangzhou
ADMIN_NAME=admin
ADMIN_SECRET=REPLACE_WITH_ADMIN_PASSWORD
APP_CREDENTIAL_ENCRYPTION_KEY=REPLACE_WITH_BASE64_KEY
APP_LOGGING_PATH=logs
```

可以用 `openssl rand -hex 32` 生成 JWT 密钥或密码，用 `openssl rand -base64 32` 生成凭证加密密钥。保存后限制文件读取权限，例如 `chmod 600 /etc/fun-agentcore/runtime.env`，并确保实际部署账号可以读取。

| 配置 | 说明 |
|---|---|
| `DB_HOST`、`DB_PORT`、`DB_NAME`、`DB_USERNAME`、`DB_PASSWORD` | **全部必需**，指定独立数据库连接 |
| `JWT_SECRET`、`JWT_EXPIRATION` | **全部必需**，用于 Fun-AgentCore 登录令牌；示例有效期为 `24h` |
| `REGION_ID` | **必需**，新数据库的云资源地域，如 `cn-hangzhou` |
| `SERVER_PORT` | 本文使用 `8082`；未设置时应用默认端口为 `8080` |
| `ADMIN_NAME`、`ADMIN_SECRET` | 管理员账号配置；每次启动都会同步管理员用户名和密码，后台改密后也应同步部署配置 |
| `APP_CREDENTIAL_ENCRYPTION_KEY` | 新数据库的云凭证加密密钥，需为 Base64 编码的 32 字节；已有数据库优先使用库中保存的密钥 |
| `APP_LOGGING_PATH` | 日志目录，默认相对于进程工作目录的 `logs` |
| `AGENTCORE_ENDPOINT` | 可选，覆盖 AgentCore 公共 API 端点；通常按地域自动解析即可 |
| `AGENTCORE_MEMORY_MCP_MARKET_ITEM_ID` | 可选，覆盖当前部署使用的官方记忆 MCP 模板；已配置的地域默认映射见 `application.yml` |
| `AGENTCORE_MEMORY_MCP_EXECUTION_ROLE_ARN` | 可选，覆盖记忆 MCP 执行角色；默认按系统配置的账号 UID 生成 |

必需项必须通过进程环境变量传入，仅修改 `application.yml` 的默认值不能替代环境变量校验。首次启动会将地域和凭证加密密钥初始化到数据库；后续启动优先使用库中已有值，单独修改环境变量不会覆盖这些已保存配置。

云账号 AK/SK 和账号 UID 在启动后的管理后台“系统设置”中配置，Fun-AgentCore 将其保存到自己的数据库。它们与上述数据库连接、JWT 配置分开管理。

## 5. JAR 部署与托管

以下为 Linux systemd 示例，在仓库根目录复制已构建的包。首次部署先创建运行账号和目录：

```bash
sudo useradd --system --user-group --no-create-home \
  --home-dir /opt/fun-agentcore --shell /usr/sbin/nologin fun-agentcore
sudo install -d -o fun-agentcore -g fun-agentcore /opt/fun-agentcore/logs
sudo install -m 644 ./*-server/target/*-SNAPSHOT.jar \
  /opt/fun-agentcore/app.jar
sudo chown fun-agentcore:fun-agentcore /etc/fun-agentcore/runtime.env
sudo chmod 600 /etc/fun-agentcore/runtime.env
```

先以前台方式确认配置和数据库连接：

```bash
sudo -u fun-agentcore /bin/bash -c '
  set -a
  . /etc/fun-agentcore/runtime.env
  set +a
  cd /opt/fun-agentcore
  exec /usr/bin/java -jar app.jar
'
```

`/usr/bin/java` 应指向选定的 Java 17 运行时，可按部署机器实际路径调整。前台启动确认后按 Ctrl+C 停止，再创建 `/etc/systemd/system/fun-agentcore.service`：

```ini
[Unit]
Description=Fun-AgentCore
Wants=network-online.target
After=network-online.target

[Service]
Type=simple
User=fun-agentcore
Group=fun-agentcore
WorkingDirectory=/opt/fun-agentcore
EnvironmentFile=/etc/fun-agentcore/runtime.env
ExecStart=/usr/bin/java -jar /opt/fun-agentcore/app.jar
Restart=on-failure
RestartSec=5

[Install]
WantedBy=multi-user.target
```

启用服务：

```bash
sudo systemctl daemon-reload
sudo systemctl enable --now fun-agentcore
sudo systemctl status fun-agentcore
```

## 6. Docker 部署

Dockerfile 直接使用第 2 节生成的 JAR。它不在镜像构建阶段编译源码，也不包含数据库。

在仓库根目录构建镜像：

```bash
docker build -t fun-agentcore:local .
```

准备第 4 节的环境文件后运行：

```bash
sudo mkdir -p /var/log/fun-agentcore
sudo docker run -d \
  --name fun-agentcore \
  --restart unless-stopped \
  --env-file /etc/fun-agentcore/runtime.env \
  -p 8082:8082 \
  -v /var/log/fun-agentcore:/app/logs \
  fun-agentcore:local
```

环境文件中的 `SERVER_PORT=8082` 与端口映射对应。`DB_HOST` 必须是容器内可以访问的数据库地址；容器中的 `127.0.0.1` 指容器自身，不能用于访问宿主机数据库。数据库数据由数据库服务持久化，应用日志写入挂载目录。

JAR 托管和 Docker 是两种替代方式，同一端口只启动其中一种。

## 7. 首次使用配置

1. 打开 `/admin/`，使用 `ADMIN_NAME`、`ADMIN_SECRET` 配置的管理员账号登录。
2. 在系统设置中保存云账号 AK/SK、需要时的 STS Token，以及账号 UID。UID 用于默认执行角色等资源配置。云凭证应具备所用 AgentCore 资源及相关云服务的访问权限，运行资源所需的默认角色也需要在云账号中准备好。
3. 确认工作空间目录能够读取既有 AgentCore 工作空间。工作空间在 AgentCore 创建，Fun-AgentCore 管理授权。
4. 创建用户组和用户；需要开放注册时指定默认用户组，配置邮件及注册开关。邮件配置通过管理 API 设置，接口见 [API 列表](API_REFERENCE.md)；SSO、飞书、钉钉、企业微信按实际使用方式配置。
5. 为用户组或用户授予工作空间权限，再选择 `ALL` 或 `SELECTED` 资源范围，并配置创建配额。新数据库的系统默认创建配额为 `0`，需要创建资源的用户必须获得相应额度。
6. 为用户准备可使用的模型连接、模型等资源，登录用户端验证工作空间选择、资源列表、Agent 创建和对话。

云资源配置和本地管理配置都保存在 Fun-AgentCore 数据库中。升级服务应保留数据库及其加密密钥，不重复初始化空库。

### 知识库来源的默认执行角色

使用 OSS／飞书导入前，由云账号管理员在 **Fun-AgentCore 配置凭据所属的阿里云账号**中完成一次授权：

1. 登录 AgentCore 控制台，进入任一知识库的外部来源配置。
2. 对默认角色 `AliyunAgentCoreKnowledgeBaseDefaultRole` 执行快捷授权。授权完成后即可退出来源表单，无需为此创建来源。
3. 飞书来源需要 `AliyunAgentCoreKnowledgeBaseFullAccess`；OSS 来源同时需要 `AliyunOSSReadOnlyAccess`。两种来源都要使用时，为同一角色授权这两个系统策略。

也可在 RAM 控制台手动创建同名角色，可信服务设为 `eventbridge.aliyuncs.com`，并附加上述系统策略。这个角色由 EventBridge 扮演，不需要另外创建或填写 AK/SK。Fun-AgentCore 用户页面自动填写默认角色名，普通用户只配置来源信息；编辑已有来源时沿用原角色。

知识库页面分为“知识库”和“知识库连接”两个页签。原生知识库先创建，再上传文件或配置来源；用户页面将文件传给 Fun-AgentCore 后端，再由后端使用平台返回的预签名地址上传 OSS 并确认处理。单文件上限 50MB，请求总大小上限 52MB；部署时为反向代理配置至少 52MB 的请求体限制和能够容纳文件传输的超时（例如 180 秒）。CLI 仍可使用申请地址、文件直传、确认上传的三步接口。来源保存后需点击“启动”执行导入。知识库连接用于接入已有百炼、OTS 知识库，独立管理，不随原生知识库创建自动生成。

管理员还需按工作空间分配 `KnowledgeBase` 创建配额（初始默认值为 0），或在指定资源授权中分配已有知识库。知识库连接仍按工具（`Mcp`）授权及计额。

## 8. 健康检查、访问入口与日志

```bash
curl --fail --silent --show-error --retry 10 --retry-connrefused --retry-delay 2 \
  http://127.0.0.1:8082/health
curl --fail --silent --show-error -o /dev/null http://127.0.0.1:8082/user/
curl --fail --silent --show-error -o /dev/null http://127.0.0.1:8082/admin/
```

| 入口 | 地址 |
|---|---|
| 用户端 | `http://<部署地址>:8082/user/` |
| 管理端 | `http://<部署地址>:8082/admin/` |
| Swagger UI | 后端 `application.yml` 中的 `springdoc.swagger-ui.path`，拼接服务根地址 |
| OpenAPI JSON | 服务根地址 + `/api` + 后端 `application.yml` 中的 `springdoc.api-docs.path` |

使用统一域名时，将 `/user/`、`/admin/`、`/api/` 和 CLI 下载路径 `/cli/` 转发到同一个服务。对话使用 SSE，反向代理需关闭响应缓冲，并为流式请求配置足够的读取超时。

应用日志为 `APP_LOGGING_PATH` 下的 `system.log` 和 `access.log`。systemd 启动日志可用 `journalctl -u fun-agentcore -f` 查看；容器启动日志可用 `docker logs -f fun-agentcore` 查看。

## 9. 更新部署

先构建新版本，成功后再替换运行包。JAR 部署可在仓库根目录执行：

```bash
sudo systemctl stop fun-agentcore
sudo install -m 644 ./*-server/target/*-SNAPSHOT.jar \
  /opt/fun-agentcore/app.jar
sudo systemctl start fun-agentcore
```

Docker 部署先构建新镜像，再停止、删除旧应用容器，按第 6 节使用原环境文件和日志挂载启动新容器。保留外部数据库；新服务启动时自动执行数据库迁移。升级前保留数据库备份和原发布包，回退时同时核对原版本对数据库结构的兼容性。

重启后执行第 8 节健康检查，并验证管理员登录、工作空间目录和用户端资源读取。刷新浏览器以加载新的前端资源。

## 10. 本地开发与校验

本地脚本使用开发数据库账号和开发用配置。初始化数据库、只启动后端：

```bash
./scripts/init-local-db.sh
./scripts/start-dev-backend.sh
```

另开终端，分别在两个前端目录执行 `pnpm install`、`pnpm dev`。用户端默认 `3016`，管理端默认 `3020`，两者通过开发服务器代理访问 `8082`；修改前端可热更新。也可用 `./scripts/start-dev.sh` 构建前端后由后端统一提供页面。

常用校验：

```bash
mvn test -DskipFrontend=true -DskipCli=true

(cd ./*-web/*-frontend && pnpm typecheck && pnpm test)
(cd ./*-web/*-admin && pnpm typecheck)
(cd ./*-cli && go test ./... && go build ./...)
```

HTTP E2E 的独立数据库和运行方式见 [E2E 说明](E2E.md)。
