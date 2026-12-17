-- AgentCore-native FunAgent database baseline.
-- This schema is intentionally independent from the legacy service database.

CREATE TABLE `user_group` (
    `id` char(36) NOT NULL,
    `name` varchar(128) NOT NULL,
    `description` varchar(512) DEFAULT NULL,
    `is_default` tinyint(1) NOT NULL DEFAULT 0,
    `created_at` datetime(3) DEFAULT CURRENT_TIMESTAMP(3),
    `updated_at` datetime(3) DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='FunAgent user groups';

CREATE TABLE `user_group_workspace` (
    `id` char(36) NOT NULL,
    `user_group_id` char(36) NOT NULL,
    `workspace_id` varchar(128) NOT NULL,
    `workspace_name` varchar(256) DEFAULT NULL,
    `access_mode` varchar(16) NOT NULL DEFAULT 'SELECTED' COMMENT 'ALL or SELECTED',
    `updated_at` datetime(3) DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_ug_workspace` (`user_group_id`, `workspace_id`),
    CONSTRAINT `fk_ugw_user_group` FOREIGN KEY (`user_group_id`) REFERENCES `user_group` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='User-group Workspace grants';

CREATE TABLE `user_group_resource` (
    `id` char(36) NOT NULL,
    `user_group_id` char(36) NOT NULL,
    `resource_kind` varchar(32) NOT NULL,
    `resource_id` varchar(128) NOT NULL,
    `workspace_id` varchar(128) NOT NULL,
    `resource_name` varchar(256) DEFAULT NULL,
    `workspace_name` varchar(256) DEFAULT NULL,
    `created_at` datetime(3) DEFAULT CURRENT_TIMESTAMP(3),
    `updated_at` datetime(3) DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_ug_workspace_resource` (`user_group_id`, `workspace_id`, `resource_kind`, `resource_id`),
    KEY `idx_ug_resource_workspace` (`workspace_id`),
    CONSTRAINT `fk_ugr_user_group` FOREIGN KEY (`user_group_id`) REFERENCES `user_group` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='User-group AgentCore resource grants';

CREATE TABLE `user` (
    `id` char(36) NOT NULL,
    `username` varchar(128) NOT NULL,
    `email` varchar(256) NOT NULL,
    `display_name` varchar(128) DEFAULT NULL,
    `password_hash` varchar(255) DEFAULT NULL,
    `avatar_url` varchar(512) DEFAULT NULL,
    `sso_id` varchar(256) DEFAULT NULL,
    `user_group_id` char(36) NOT NULL,
    `status` tinyint NOT NULL DEFAULT 1,
    `last_login_at` datetime(3) DEFAULT NULL,
    `created_at` datetime(3) DEFAULT CURRENT_TIMESTAMP(3),
    `updated_at` datetime(3) DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_user_username` (`username`),
    UNIQUE KEY `uk_user_email` (`email`),
    CONSTRAINT `fk_user_group` FOREIGN KEY (`user_group_id`) REFERENCES `user_group` (`id`) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='FunAgent users';

CREATE TABLE `user_extra_workspace` (
    `id` char(36) NOT NULL,
    `user_id` char(36) NOT NULL,
    `workspace_id` varchar(128) NOT NULL,
    `workspace_name` varchar(256) DEFAULT NULL,
    `access_mode` varchar(16) NOT NULL DEFAULT 'SELECTED' COMMENT 'ALL or SELECTED',
    `created_at` datetime(3) DEFAULT CURRENT_TIMESTAMP(3),
    `updated_at` datetime(3) DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_user_workspace` (`user_id`, `workspace_id`),
    CONSTRAINT `fk_uew_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Direct per-user Workspace grants';

CREATE TABLE `user_extra_resource` (
    `id` char(36) NOT NULL,
    `user_id` char(36) NOT NULL,
    `resource_kind` varchar(32) NOT NULL,
    `resource_id` varchar(128) NOT NULL,
    `workspace_id` varchar(128) NOT NULL,
    `resource_name` varchar(256) DEFAULT NULL,
    `workspace_name` varchar(256) DEFAULT NULL,
    `created_at` datetime(3) DEFAULT CURRENT_TIMESTAMP(3),
    `updated_at` datetime(3) DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_user_workspace_resource` (`user_id`, `workspace_id`, `resource_kind`, `resource_id`),
    KEY `idx_user_resource_workspace` (`workspace_id`),
    CONSTRAINT `fk_uer_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Direct per-user AgentCore resource grants';

CREATE TABLE `administrator` (
    `id` char(36) NOT NULL,
    `admin_id` varchar(64) NOT NULL,
    `username` varchar(64) NOT NULL,
    `password_hash` varchar(255) NOT NULL,
    `last_login_time` datetime(3) DEFAULT NULL,
    `created_at` datetime(3) DEFAULT CURRENT_TIMESTAMP(3),
    `updated_at` datetime(3) DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_admin_id` (`admin_id`),
    UNIQUE KEY `uk_admin_username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='FunAgent administrators';

CREATE TABLE `auth_config` (
    `id` char(36) NOT NULL,
    `allow_user_registration` tinyint(1) NOT NULL DEFAULT 1,
    `use_sso` tinyint(1) NOT NULL DEFAULT 0,
    `sso_protocol_type` varchar(32) DEFAULT NULL,
    `idp_url` varchar(512) DEFAULT NULL,
    `entity_id` varchar(256) DEFAULT NULL,
    `client_id` varchar(256) DEFAULT NULL,
    `x509_certificate` text DEFAULT NULL,
    `acs_url` varchar(512) DEFAULT NULL,
    `slo_url` varchar(512) DEFAULT NULL,
    `client_secret` varchar(512) DEFAULT NULL,
    `corp_id` varchar(256) DEFAULT NULL,
    `authorization_uri` varchar(512) DEFAULT NULL,
    `token_uri` varchar(512) DEFAULT NULL,
    `scope` varchar(256) DEFAULT NULL,
    `issuer_uri` varchar(512) DEFAULT NULL,
    `redirect_uri` varchar(512) DEFAULT NULL,
    `created_at` datetime(3) DEFAULT CURRENT_TIMESTAMP(3),
    `updated_at` datetime(3) DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Authentication configuration';

CREATE TABLE `email_config` (
    `id` char(36) NOT NULL,
    `smtp_host` varchar(256) DEFAULT NULL,
    `smtp_port` int DEFAULT NULL,
    `sender_email` varchar(256) DEFAULT NULL,
    `sender_name` varchar(128) DEFAULT NULL,
    `email_account` varchar(256) DEFAULT NULL,
    `auth_password` varchar(512) DEFAULT NULL,
    `encryption` varchar(32) DEFAULT NULL,
    `created_at` datetime(3) DEFAULT CURRENT_TIMESTAMP(3),
    `updated_at` datetime(3) DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Email configuration';

CREATE TABLE `key_credential` (
    `id` char(36) NOT NULL,
    `access_key` varchar(256) DEFAULT NULL,
    `secret_key` varchar(512) DEFAULT NULL,
    `sts_token` varchar(1024) DEFAULT NULL,
    `created_at` datetime(3) DEFAULT CURRENT_TIMESTAMP(3),
    `updated_at` datetime(3) DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='AgentCore SDK credentials';

CREATE TABLE `web_properties` (
    `pro_k` varchar(256) NOT NULL,
    `pro_v` text DEFAULT NULL,
    `created_at` datetime(3) DEFAULT CURRENT_TIMESTAMP(3),
    `updated_at` datetime(3) DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (`pro_k`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='FunAgent web properties';

CREATE TABLE `admin_api_key` (
    `id` varchar(36) NOT NULL,
    `admin_id` varchar(36) NOT NULL,
    `name` varchar(128) NOT NULL,
    `api_key` varchar(64) NOT NULL,
    `key_prefix` varchar(16) NOT NULL,
    `status` tinyint NOT NULL DEFAULT 1,
    `last_used_at` datetime(3) DEFAULT NULL,
    `expires_at` datetime(3) DEFAULT NULL,
    `created_at` datetime(3) DEFAULT CURRENT_TIMESTAMP(3),
    `updated_at` datetime(3) DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_admin_api_key` (`api_key`),
    KEY `idx_admin_api_key_admin` (`admin_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Administrator API keys';

CREATE TABLE `background_task` (
    `id` varchar(64) NOT NULL,
    `task_type` varchar(64) NOT NULL,
    `status` varchar(32) NOT NULL,
    `phase` varchar(128) DEFAULT NULL,
    `progress` int NOT NULL DEFAULT 0,
    `message` varchar(2000) DEFAULT NULL,
    `payload_text` longtext DEFAULT NULL,
    `result_json` longtext DEFAULT NULL,
    `created_at` datetime(3) NOT NULL,
    `updated_at` datetime(3) NOT NULL,
    PRIMARY KEY (`id`),
    KEY `idx_background_task_type_status` (`task_type`, `status`),
    KEY `idx_background_task_updated` (`updated_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Asynchronous FunAgent tasks';

CREATE TABLE `user_workspace_quota` (
    `id` char(36) NOT NULL,
    `user_id` char(36) NOT NULL,
    `workspace_id` varchar(128) NOT NULL,
    `resource_type` varchar(64) NOT NULL,
    `limit_value` bigint NOT NULL,
    `created_at` datetime(3) DEFAULT CURRENT_TIMESTAMP(3),
    `updated_at` datetime(3) DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_user_workspace_resource_quota` (`user_id`, `workspace_id`, `resource_type`),
    CONSTRAINT `fk_uwq_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Per-user per-Workspace creation quota';

CREATE TABLE `user_group_workspace_quota` (
    `id` char(36) NOT NULL,
    `user_group_id` char(36) NOT NULL,
    `workspace_id` varchar(128) NOT NULL,
    `resource_type` varchar(64) NOT NULL,
    `limit_value` bigint NOT NULL,
    `created_at` datetime(3) DEFAULT CURRENT_TIMESTAMP(3),
    `updated_at` datetime(3) DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_group_workspace_resource_quota` (`user_group_id`, `workspace_id`, `resource_type`),
    CONSTRAINT `fk_ugwq_user_group` FOREIGN KEY (`user_group_id`) REFERENCES `user_group` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Per-user-group per-Workspace quota defaults';

CREATE TABLE `system_resource_quota_default` (
    `id` char(36) NOT NULL,
    `resource_type` varchar(64) NOT NULL,
    `limit_value` bigint NOT NULL,
    `created_at` datetime(3) DEFAULT CURRENT_TIMESTAMP(3),
    `updated_at` datetime(3) DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_system_resource_quota_type` (`resource_type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='System creation quota defaults';

CREATE TABLE `agentcore_resource_ownership` (
    `id` char(36) NOT NULL,
    `user_id` char(36) NOT NULL,
    `workspace_id` varchar(128) NOT NULL,
    `resource_type` varchar(64) NOT NULL,
    `resource_id` varchar(128) NOT NULL,
    `resource_name` varchar(256) DEFAULT NULL,
    `created_at` datetime(3) DEFAULT CURRENT_TIMESTAMP(3),
    `updated_at` datetime(3) DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_agentcore_resource` (`workspace_id`, `resource_type`, `resource_id`),
    KEY `idx_agentcore_resource_creator` (`user_id`, `workspace_id`, `resource_type`),
    CONSTRAINT `fk_agentcore_resource_owner` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Creator mapping for AgentCore quota accounting';

INSERT INTO `system_resource_quota_default`
    (`id`, `resource_type`, `limit_value`, `created_at`, `updated_at`)
VALUES
    (UUID(), 'ManagedAgent', 0, NOW(3), NOW(3)),
    (UUID(), 'CustomAgent', 0, NOW(3), NOW(3)),
    (UUID(), 'ExternalAgent', 0, NOW(3), NOW(3)),
    (UUID(), 'ModelConnection', 0, NOW(3), NOW(3)),
    (UUID(), 'Model', 0, NOW(3), NOW(3)),
    (UUID(), 'Credential', 0, NOW(3), NOW(3)),
    (UUID(), 'Mcp', 0, NOW(3), NOW(3)),
    (UUID(), 'MemoryStore', 0, NOW(3), NOW(3)),
    (UUID(), 'ServiceEndpoint', 0, NOW(3), NOW(3)),
    (UUID(), 'Skill', 0, NOW(3), NOW(3));
