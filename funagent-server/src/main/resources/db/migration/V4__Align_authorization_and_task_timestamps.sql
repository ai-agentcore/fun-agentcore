-- Keep the AgentCore-native schema aligned with the fields used by the entities
-- while preserving the timestamp precision of the original FunAgent tables.

ALTER TABLE `admin_api_key`
    MODIFY COLUMN `created_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    MODIFY COLUMN `updated_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
        ON UPDATE CURRENT_TIMESTAMP(3);

ALTER TABLE `background_task`
    MODIFY COLUMN `created_at` datetime(6) NOT NULL,
    MODIFY COLUMN `updated_at` datetime(6) NOT NULL;
