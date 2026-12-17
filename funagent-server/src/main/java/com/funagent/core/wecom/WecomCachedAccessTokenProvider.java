package com.funagent.core.wecom;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import java.util.concurrent.TimeUnit;
import org.springframework.stereotype.Component;

/**
 * Caches WeCom <a href="https://qyapi.weixin.qq.com/cgi-bin/gettoken">gettoken</a> {@code access_token} in-process
 * until shortly before {@code expires_in}.
 */
@Component
public class WecomCachedAccessTokenProvider {

    private static final long SAFETY_SECONDS = 120;

    private final Cache<String, Cached> cache =
            Caffeine.newBuilder().maximumSize(512).build();

    public String getAccessToken(String corpId, String secret) {
        if (corpId == null || secret == null) {
            throw new IllegalArgumentException("corpId and secret must not be null");
        }
        String key = corpId + "\u0000" + secret;
        Cached hit = cache.getIfPresent(key);
        if (hit != null && hit.expiresAtEpochMs > System.currentTimeMillis()) {
            return hit.token;
        }
        WecomApiClient.AccessTokenResult fetched = WecomApiClient.fetchAccessToken(corpId, secret);
        long ttlSeconds = Math.max(60L, fetched.getExpiresInSeconds() - SAFETY_SECONDS);
        long expiresAt = System.currentTimeMillis() + TimeUnit.SECONDS.toMillis(ttlSeconds);
        cache.put(key, new Cached(fetched.getAccessToken(), expiresAt));
        return fetched.getAccessToken();
    }

    private static final class Cached {
        final String token;
        final long expiresAtEpochMs;

        Cached(String token, long expiresAtEpochMs) {
            this.token = token;
            this.expiresAtEpochMs = expiresAtEpochMs;
        }
    }
}
