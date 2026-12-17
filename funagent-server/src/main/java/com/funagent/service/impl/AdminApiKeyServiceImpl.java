package com.funagent.service.impl;

import cn.hutool.core.util.StrUtil;
import com.funagent.core.exception.BusinessException;
import com.funagent.core.exception.ErrorCode;
import com.funagent.dto.params.admin.CreateApiKeyParam;
import com.funagent.dto.params.admin.UpdateApiKeyParam;
import com.funagent.dto.result.admin.ApiKeyResult;
import com.funagent.entity.AdminApiKey;
import com.funagent.repository.AdminApiKeyRepository;
import com.funagent.service.AdminApiKeyService;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.List;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class AdminApiKeyServiceImpl implements AdminApiKeyService {

    private static final int MAX_KEYS_PER_ADMIN = 10;
    private static final int KEY_BYTE_LENGTH = 32;
    private static final String KEY_PREFIX = "fak_";
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    /** 节流窗口：在此时间内不重复更新 lastUsedAt，避免高频请求写放大。 */
    private static final Duration LAST_USED_UPDATE_THROTTLE = Duration.ofMinutes(5);

    private final AdminApiKeyRepository adminApiKeyRepository;

    @Override
    @Transactional
    public ApiKeyResult createApiKey(String adminId, CreateApiKeyParam param) {
        long count = adminApiKeyRepository.countByAdminId(adminId);
        if (count >= MAX_KEYS_PER_ADMIN) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST, "每个管理员最多创建 " + MAX_KEYS_PER_ADMIN + " 个 API Key");
        }

        String rawKey = generateApiKey();
        String prefix = rawKey.substring(0, KEY_PREFIX.length() + 4) + "...";

        LocalDateTime expiresAt = null;
        if (param.getExpireDays() != null && param.getExpireDays() > 0) {
            expiresAt = LocalDateTime.now().plusDays(param.getExpireDays());
        }

        AdminApiKey entity = AdminApiKey.builder()
                .adminId(adminId)
                .name(param.getName())
                .apiKey(rawKey)
                .prefix(prefix)
                .status(1)
                .expiresAt(expiresAt)
                .build();
        adminApiKeyRepository.save(entity);

        return toResult(entity, rawKey);
    }

    @Override
    public List<ApiKeyResult> listApiKeys(String adminId) {
        return adminApiKeyRepository.findByAdminIdOrderByCreateAtDesc(adminId).stream()
                .map(e -> toResult(e, null))
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public ApiKeyResult updateApiKey(String adminId, String keyId, UpdateApiKeyParam param) {
        AdminApiKey entity = adminApiKeyRepository.findByIdAndAdminId(keyId, adminId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "API Key", keyId));

        if (StrUtil.isNotBlank(param.getName())) {
            entity.setName(param.getName());
        }
        if (param.getStatus() != null) {
            entity.setStatus(param.getStatus());
        }
        adminApiKeyRepository.save(entity);
        return toResult(entity, null);
    }

    @Override
    @Transactional
    public void deleteApiKey(String adminId, String keyId) {
        AdminApiKey entity = adminApiKeyRepository.findByIdAndAdminId(keyId, adminId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "API Key", keyId));
        adminApiKeyRepository.delete(entity);
    }

    @Override
    @Transactional(readOnly = true)
    public String authenticateByApiKey(String rawKey) {
        if (StrUtil.isBlank(rawKey) || !rawKey.startsWith(KEY_PREFIX)) {
            return null;
        }
        return adminApiKeyRepository.findByApiKey(rawKey)
                .filter(k -> k.getStatus() == 1)
                .filter(k -> k.getExpiresAt() == null || k.getExpiresAt().isAfter(LocalDateTime.now()))
                .map(k -> {
                    maybeUpdateLastUsedAt(k);
                    return k.getAdminId();
                })
                .orElse(null);
    }

    /**
     * 节流更新 lastUsedAt：
     * - 首次使用或距离上次更新超过节流窗口时，异步写库；
     * - 否则跳过，避免高频 API 调用导致的写放大。
     * 异步失败不影响认证结果。
     */
    private void maybeUpdateLastUsedAt(AdminApiKey key) {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime lastUsedAt = key.getLastUsedAt();
        if (lastUsedAt != null
                && Duration.between(lastUsedAt, now).compareTo(LAST_USED_UPDATE_THROTTLE) < 0) {
            return;
        }
        try {
            selfProxy().updateLastUsedAtAsync(key.getId(), now);
        } catch (Exception e) {
            log.debug("schedule updateLastUsedAt failed keyId={}: {}", key.getId(), e.getMessage());
        }
    }

    @Async
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void updateLastUsedAtAsync(String keyId, LocalDateTime usedAt) {
        try {
            adminApiKeyRepository.findById(keyId).ifPresent(k -> {
                k.setLastUsedAt(usedAt);
                adminApiKeyRepository.save(k);
            });
        } catch (Exception e) {
            log.warn("updateLastUsedAtAsync failed keyId={}", keyId, e);
        }
    }

    /**
     * 获取自身的 Spring 代理，使 {@link Async} / {@link Transactional} 注解在自调用时仍生效。
     * 通过 setter 注入避免循环依赖初始化问题。
     */
    private AdminApiKeyServiceImpl self;

    @Autowired
    public void setSelf(@Lazy AdminApiKeyServiceImpl self) {
        this.self = self;
    }

    private AdminApiKeyServiceImpl selfProxy() {
        return self != null ? self : this;
    }

    private static String generateApiKey() {
        byte[] bytes = new byte[KEY_BYTE_LENGTH];
        SECURE_RANDOM.nextBytes(bytes);
        String encoded = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        return KEY_PREFIX + encoded;
    }

    private static ApiKeyResult toResult(AdminApiKey entity, String fullKey) {
        return ApiKeyResult.builder()
                .id(entity.getId())
                .name(entity.getName())
                .prefix(entity.getPrefix())
                .apiKey(fullKey)
                .status(entity.getStatus())
                .lastUsedAt(entity.getLastUsedAt())
                .expiresAt(entity.getExpiresAt())
                .createdAt(entity.getCreateAt())
                .build();
    }
}
