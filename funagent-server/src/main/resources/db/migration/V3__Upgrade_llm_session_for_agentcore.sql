-- Upgrade an existing AgentRun-shaped conversation table without discarding history.
-- Fresh AgentCore-native databases already have these columns from V2; every step is
-- guarded so the migration is safe for both layouts.

SET @ddl = IF(
    EXISTS(
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = DATABASE()
          AND table_name = 'user_llm_session'
          AND column_name = 'workspace_id'
    ),
    'SELECT 1',
    'ALTER TABLE `user_llm_session` ADD COLUMN `workspace_id` varchar(128) NULL AFTER `user_id`'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    EXISTS(
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = DATABASE()
          AND table_name = 'user_llm_session'
          AND column_name = 'agent_id'
    ),
    'SELECT 1',
    'ALTER TABLE `user_llm_session` ADD COLUMN `agent_id` varchar(128) NULL AFTER `workspace_id`'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    EXISTS(
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = DATABASE()
          AND table_name = 'user_llm_session'
          AND column_name = 'agent_name'
    ),
    'SELECT 1',
    'ALTER TABLE `user_llm_session` ADD COLUMN `agent_name` varchar(256) NULL AFTER `agent_id`'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    EXISTS(
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = DATABASE()
          AND table_name = 'user_llm_session'
          AND column_name = 'updated_at'
    ),
    'SELECT 1',
    'ALTER TABLE `user_llm_session` ADD COLUMN `updated_at` datetime(3) NULL AFTER `created_at`'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- Preserve legacy rows. They remain isolated from real AgentCore workspaces until a
-- dedicated product migration maps them to an actual Workspace ID.
UPDATE `user_llm_session`
SET `workspace_id` = COALESCE(`workspace_id`, '__legacy__'),
    `updated_at` = COALESCE(`updated_at`, `end_time`, `start_time`, `created_at`, CURRENT_TIMESTAMP(3));

SET @ddl = IF(
    EXISTS(
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = DATABASE()
          AND table_name = 'user_llm_session'
          AND column_name = 'agent_runtime_id'
    ),
    'UPDATE `user_llm_session` SET `agent_id` = COALESCE(`agent_id`, `agent_runtime_id`)',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    EXISTS(
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = DATABASE()
          AND table_name = 'user_llm_session'
          AND column_name = 'agent_runtime_name'
    ),
    'UPDATE `user_llm_session` SET `agent_name` = COALESCE(`agent_name`, `agent_runtime_name`)',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- Legacy rows always have agent_runtime_id, while fresh V2 rows already have agent_id.
ALTER TABLE `user_llm_session`
    MODIFY COLUMN `workspace_id` varchar(128) NOT NULL COMMENT 'AgentCore Workspace ID',
    MODIFY COLUMN `agent_id` varchar(128) NOT NULL COMMENT 'AgentCore Agent ID',
    MODIFY COLUMN `updated_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
        ON UPDATE CURRENT_TIMESTAMP(3);

-- Retained legacy columns must not block new AgentCore-native inserts.
SET @ddl = IF(
    EXISTS(
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = DATABASE()
          AND table_name = 'user_llm_session'
          AND column_name = 'agent_runtime_id'
    ),
    'ALTER TABLE `user_llm_session` MODIFY COLUMN `agent_runtime_id` varchar(128) NULL',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    EXISTS(
        SELECT 1 FROM information_schema.statistics
        WHERE table_schema = DATABASE()
          AND table_name = 'user_llm_session'
          AND index_name = 'uk_user_workspace_agent_session'
    ),
    'SELECT 1',
    'ALTER TABLE `user_llm_session` ADD UNIQUE KEY `uk_user_workspace_agent_session` (`user_id`, `workspace_id`, `agent_id`, `session_id`)'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    EXISTS(
        SELECT 1 FROM information_schema.statistics
        WHERE table_schema = DATABASE()
          AND table_name = 'user_llm_session'
          AND index_name = 'idx_user_workspace_agent_updated'
    ),
    'SELECT 1',
    'ALTER TABLE `user_llm_session` ADD KEY `idx_user_workspace_agent_updated` (`user_id`, `workspace_id`, `agent_id`, `updated_at`)'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    EXISTS(
        SELECT 1 FROM information_schema.statistics
        WHERE table_schema = DATABASE()
          AND table_name = 'user_llm_session'
          AND index_name = 'idx_user_workspace_updated'
    ),
    'SELECT 1',
    'ALTER TABLE `user_llm_session` ADD KEY `idx_user_workspace_updated` (`user_id`, `workspace_id`, `updated_at`)'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
