-- UserGroupWorkspace maps created_at, but the initial native baseline omitted it.
-- Guard the change for databases where the column has already been added.
SET @group_workspace_created_at_exists = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'user_group_workspace'
      AND COLUMN_NAME = 'created_at'
);
SET @group_workspace_created_at_sql = IF(
    @group_workspace_created_at_exists = 0,
    'ALTER TABLE `user_group_workspace` ADD COLUMN `created_at` datetime(3) DEFAULT CURRENT_TIMESTAMP(3) AFTER `access_mode`',
    'SELECT 1'
);
PREPARE group_workspace_created_at_stmt FROM @group_workspace_created_at_sql;
EXECUTE group_workspace_created_at_stmt;
DEALLOCATE PREPARE group_workspace_created_at_stmt;
