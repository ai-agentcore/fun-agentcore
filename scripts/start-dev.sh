#!/bin/bash

# 切换到项目根目录（脚本位于 scripts/ 下）
cd "$(dirname "$0")/.." || exit 1

export DB_HOST=127.0.0.1
export DB_PORT=3306
export DB_NAME=${DB_NAME:-agentcore_funagent}
export DB_USERNAME=funagent
export DB_PASSWORD=funagent123
export JWT_SECRET=Serverless123
export JWT_EXPIRATION=24h
export REGION_ID=cn-hangzhou
export SERVER_PORT=${SERVER_PORT:-8082}

cd funagent-web/funagent-admin && pnpm install && cd ../..
cd funagent-web/funagent-frontend && pnpm install && cd ../..

mvn clean compile -pl funagent-server
mvn spring-boot:run -pl funagent-server
