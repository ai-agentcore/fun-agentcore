package com.funagent.core.utils;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.RemovalCause;
import com.github.benmanes.caffeine.cache.RemovalListener;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/**
 * Caffeine cache utility.
 *
 * <p>Provides: write-expire cache (minutes), optional expire callback; access-expire LRU cache
 * (seconds), optional removal listener.
 */
public class CacheUtil {

    /**
     * Create cache that expires after write.
     *
     * @param expireAfterWriteMinutes expire after N minutes from last write
     * @return Caffeine cache (max 10000 entries, initial 10)
     */
    public static <K, V> Cache<K, V> newCache(long expireAfterWriteMinutes) {
        return Caffeine.newBuilder()
                .initialCapacity(10)
                .maximumSize(10000)
                .expireAfterWrite(expireAfterWriteMinutes, TimeUnit.MINUTES)
                .build();
    }

    /**
     * Create cache that expires after write, with callback when entry is expired.
     *
     * @param expireAfterWriteMinutes expire after N minutes from last write
     * @param onExpire                 called when value is evicted due to expiry (value may be null)
     * @return Caffeine cache
     */
    public static <K, V> Cache<K, V> newCache(
            long expireAfterWriteMinutes, Consumer<V> onExpire) {
        return Caffeine.newBuilder()
                .initialCapacity(10)
                .maximumSize(10000)
                .expireAfterWrite(expireAfterWriteMinutes, TimeUnit.MINUTES)
                .removalListener(
                        (K key, V value, RemovalCause cause) -> {
                            if (RemovalCause.EXPIRED.equals(cause)
                                    && value != null
                                    && onExpire != null) {
                                onExpire.accept(value);
                            }
                        })
                .build();
    }

    /**
     * Create LRU cache that expires after access (no access for N seconds).
     *
     * @param expireAfterAccessSeconds expire after N seconds of no access
     * @return Caffeine cache (max 10000 entries)
     */
    public static <K, V> Cache<K, V> newLRUCache(long expireAfterAccessSeconds) {
        return Caffeine.newBuilder()
                .initialCapacity(10)
                .maximumSize(10000)
                .expireAfterAccess(expireAfterAccessSeconds, TimeUnit.SECONDS)
                .build();
    }

    /**
     * Create LRU cache with access-based expiry and removal listener.
     *
     * @param expireAfterAccessSeconds expire after N seconds of no access
     * @param removalListener         invoked when an entry is removed
     * @return Caffeine cache
     */
    public static <K, V> Cache<K, V> newLRUCache(
            long expireAfterAccessSeconds, RemovalListener<K, V> removalListener) {
        return Caffeine.newBuilder()
                .initialCapacity(10)
                .maximumSize(10000)
                .expireAfterAccess(expireAfterAccessSeconds, TimeUnit.SECONDS)
                .removalListener(removalListener)
                .build();
    }
}
