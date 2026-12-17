CREATE TABLE IF NOT EXISTS `user_llm_session` (
    `id` char(36) NOT NULL COMMENT 'UUID primary key',
    `user_id` char(36) NOT NULL COMMENT 'FunAgent user ID',
    `workspace_id` varchar(128) NOT NULL COMMENT 'AgentCore Workspace ID',
    `agent_id` varchar(128) NOT NULL COMMENT 'AgentCore Agent ID',
    `agent_name` varchar(256) DEFAULT NULL COMMENT 'Agent display name',
    `session_id` varchar(256) NOT NULL COMMENT 'FunAgent session ID / AG-UI threadId',
    `messages` json DEFAULT NULL COMMENT 'Conversation messages',
    `start_time` datetime(3) DEFAULT NULL,
    `end_time` datetime(3) DEFAULT NULL,
    `created_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    `updated_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_user_workspace_agent_session` (`user_id`, `workspace_id`, `agent_id`, `session_id`),
    KEY `idx_user_workspace_agent_updated` (`user_id`, `workspace_id`, `agent_id`, `updated_at` DESC),
    KEY `idx_user_workspace_updated` (`user_id`, `workspace_id`, `updated_at` DESC),
    CONSTRAINT `fk_uls_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='FunAgent conversation history';
