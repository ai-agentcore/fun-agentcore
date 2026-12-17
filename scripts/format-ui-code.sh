#!/bin/bash
# 依次格式化 AgentCore FunAgent 的管理端和用户端前端代码。

set -euo pipefail
cd "$(dirname "$0")/.." || exit 1

ROOT="$(pwd)"

echo "==> format: funagent-admin"
(cd "$ROOT/funagent-web/funagent-admin" && pnpm run format)

echo "==> format: funagent-frontend"
(cd "$ROOT/funagent-web/funagent-frontend" && pnpm run format)

echo "Done."
