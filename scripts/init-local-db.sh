#!/bin/bash
#
# 初始化本地 MySQL 数据库（funagent 开发环境）
# 前提：本机已安装 MySQL（brew install mysql && brew services start mysql）
#
# 使用 root 用户创建数据库和开发账号，若已存在则跳过。

set -e

MYSQL_CMD="mysql -u root"

echo "==> 创建数据库 agentcore_funagent（如不存在）..."
$MYSQL_CMD -e "CREATE DATABASE IF NOT EXISTS agentcore_funagent CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;"

echo "==> 创建用户 funagent（如不存在）并授权..."
$MYSQL_CMD -e "CREATE USER IF NOT EXISTS 'funagent'@'localhost' IDENTIFIED BY 'funagent123';"
$MYSQL_CMD -e "GRANT ALL PRIVILEGES ON agentcore_funagent.* TO 'funagent'@'localhost';"
$MYSQL_CMD -e "FLUSH PRIVILEGES;"

echo "==> 本地数据库初始化完成。"
echo "    数据库: agentcore_funagent"
echo "    用户:   funagent / funagent123"
echo "    地址:   127.0.0.1:3306"
echo ""
echo "建表由 Flyway 在应用启动时自动执行，无需手动导入 SQL。"
echo "运行 bash scripts/start-dev.sh 启动应用。"
