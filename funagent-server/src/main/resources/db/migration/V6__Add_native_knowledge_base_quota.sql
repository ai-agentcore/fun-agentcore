INSERT INTO system_resource_quota_default
    (id, resource_type, limit_value, created_at, updated_at)
VALUES
    (UUID(), 'KnowledgeBase', 0, NOW(3), NOW(3));
