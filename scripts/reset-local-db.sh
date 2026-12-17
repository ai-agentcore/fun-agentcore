#!/bin/bash
#
# 重置本地 MySQL 数据库（funagent 开发环境）
# 删除所有业务表和 Flyway 迁移记录，使数据库恢复到全新状态。
# 重启应用后 Flyway 会自动重新建表。
#
# 用法: bash scripts/reset-local-db.sh
#

set -e

DB_HOST="${DB_HOST:-127.0.0.1}"
DB_PORT="${DB_PORT:-3306}"
DB_NAME="${DB_NAME:-agentcore_funagent}"
DB_USERNAME="${DB_USERNAME:-funagent}"
DB_PASSWORD="${DB_PASSWORD:-funagent123}"

MYSQL_CMD="mysql -h ${DB_HOST} -P ${DB_PORT} -u ${DB_USERNAME} -p${DB_PASSWORD} ${DB_NAME}"

echo "========================================="
echo "  FunAgent 本地数据库重置"
echo "  数据库: ${DB_NAME} @ ${DB_HOST}:${DB_PORT}"
echo "========================================="
echo ""
echo "警告: 此操作将删除数据库 ${DB_NAME} 中的所有表和数据！"
read -p "确认继续？(y/N): " confirm
if [[ "$confirm" != "y" && "$confirm" != "Y" ]]; then
    echo "已取消。"
    exit 0
fi

echo ""
echo "==> 正在删除所有表..."

# 动态枚举当前 schema 下所有表并删除（含 flyway_schema_history、视图、孤立的旧表）。
# 不再维护写死表名清单，避免新增表后 reset 残留导致 Flyway 误以为数据库非空、
# 触发 baselineOnMigrate 跳过 V1 baseline schema 创建。
$MYSQL_CMD --skip-column-names <<SQL
SET FOREIGN_KEY_CHECKS = 0;

SET @drop_tables := (
    SELECT IFNULL(GROUP_CONCAT('\`', TABLE_NAME, '\`'), '')
    FROM INFORMATION_SCHEMA.TABLES
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_TYPE = 'BASE TABLE'
);
SET @sql := IF(@drop_tables = '', 'SELECT 1', CONCAT('DROP TABLE IF EXISTS ', @drop_tables));
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @drop_views := (
    SELECT IFNULL(GROUP_CONCAT('\`', TABLE_NAME, '\`'), '')
    FROM INFORMATION_SCHEMA.VIEWS
    WHERE TABLE_SCHEMA = DATABASE()
);
SET @sql := IF(@drop_views = '', 'SELECT 1', CONCAT('DROP VIEW IF EXISTS ', @drop_views));
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET FOREIGN_KEY_CHECKS = 1;
SQL

echo "==> 所有表已删除。"
echo ""
echo "数据库已重置为全新状态。"
echo "运行 bash scripts/start-dev.sh 启动应用，Flyway 将自动重新建表。"
