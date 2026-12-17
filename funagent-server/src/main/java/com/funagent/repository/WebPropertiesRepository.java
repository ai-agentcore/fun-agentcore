package com.funagent.repository;

import com.funagent.entity.WebProperties;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

public interface WebPropertiesRepository extends JpaRepository<WebProperties, String> {

    /**
     * 以 CAS 语义尝试抢占一个分布式租约锁。
     * pro_v 存储格式为 "{owner}|{expireEpochMs}"。
     * 允许抢占的条件：
     *   - 行当前为空（NULL 或空串）
     *   - 现有租约已过期（expire < nowMs）
     *   - 当前持有者就是自己（等价于续约）
     *
     * @return 1 表示抢占/续约成功，0 表示被其它实例持有
     */
    @Transactional
    @Modifying
    @Query(value =
            "UPDATE web_properties " +
            "SET pro_v = :newValue, updated_at = CURRENT_TIMESTAMP(3) " +
            "WHERE pro_k = :key " +
            "  AND (" +
            "        pro_v IS NULL" +
            "        OR pro_v = ''" +
            "        OR SUBSTRING_INDEX(pro_v, '|', 1) = :owner" +
            "        OR CAST(SUBSTRING_INDEX(pro_v, '|', -1) AS UNSIGNED) < :nowMs" +
            "      )",
            nativeQuery = true)
    int tryAcquireLock(
            @Param("key") String key,
            @Param("newValue") String newValue,
            @Param("nowMs") long nowMs,
            @Param("owner") String owner);

    /**
     * 续约：仅当自己仍是当前持有者时刷新过期时间。
     *
     * @return 1 表示续约成功，0 表示已不再持有（可能已被强占）
     */
    @Transactional
    @Modifying
    @Query(value =
            "UPDATE web_properties " +
            "SET pro_v = :newValue, updated_at = CURRENT_TIMESTAMP(3) " +
            "WHERE pro_k = :key " +
            "  AND SUBSTRING_INDEX(pro_v, '|', 1) = :owner",
            nativeQuery = true)
    int renewLock(
            @Param("key") String key,
            @Param("newValue") String newValue,
            @Param("owner") String owner);

    /**
     * 释放：仅当自己仍是当前持有者时清空。
     */
    @Transactional
    @Modifying
    @Query(value =
            "UPDATE web_properties " +
            "SET pro_v = '', updated_at = CURRENT_TIMESTAMP(3) " +
            "WHERE pro_k = :key " +
            "  AND SUBSTRING_INDEX(pro_v, '|', 1) = :owner",
            nativeQuery = true)
    int releaseLock(
            @Param("key") String key,
            @Param("owner") String owner);
}
