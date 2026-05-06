package com.blog.cache;

import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;
import java.util.function.Function;

@Slf4j
@Service
public class CacheService {

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    // 本地缓存（Guava Cache）
    private final LoadingCache<String, Object> localCache = CacheBuilder.newBuilder()
            .maximumSize(1000)
            .expireAfterWrite(5, TimeUnit.MINUTES)
            .build(new CacheLoader<String, Object>() {
                @Override
                public Object load(String key) throws Exception {
                    // 尝试从 Redis 加载数据（作为 Guava Cache 的回源）
                    Object value = redisTemplate.opsForValue().get(key);
                    if (value == null) {
                        throw new CacheLoader.InvalidCacheLoadException("缓存未命中且 Redis 中无数据: " + key);
                    }
                    return value;
                }
            });

    /**
     * 多级缓存读取：先查本地缓存（Guava），再查 Redis，最后通过 loadFunction 回源加载并写入两级缓存
     */
    public <T> T get(String key, Function<String, T> loadFunction, long expireSeconds, Class<T> clazz) {
        // 1. 先查本地缓存（Guava Cache）
        try {
            Object value = localCache.get(key);
            if (value != null) {
                log.debug("命中本地缓存: {}", key);
                return clazz.cast(value);
            }
        } catch (Exception e) {
            // 本地缓存加载失败（例如 Redis 回源失败），继续往下走
            log.warn("本地缓存加载失败，key: {}, error: {}", key, e.getMessage());
        }

        // 2. 查 Redis
        Object redisValue = redisTemplate.opsForValue().get(key);
        if (redisValue != null) {
            log.debug("命中 Redis 缓存: {}", key);
            T value = clazz.cast(redisValue);
            // 写入本地缓存（Guava）
            localCache.put(key, value);
            return value;
        }

        // 3. 两级缓存均未命中，调用 loadFunction 回源加载
        log.debug("缓存未命中，执行 loadFunction 回源加载: {}", key);
        T value = loadFunction.apply(key);
        if (value != null) {
            // 写入 Redis
            redisTemplate.opsForValue().set(key, value, expireSeconds, TimeUnit.SECONDS);
            // 写入本地缓存（Guava）
            localCache.put(key, value);
        }

        return value;
    }

    /**
     * 删除缓存（同时删除 Redis 和本地缓存）
     */
    public void delete(String key) {
        redisTemplate.delete(key);
        localCache.invalidate(key);
    }

    /**
     * 直接设置缓存（写入 Redis 和本地缓存）
     */
    public void set(String key, Object value, long expireSeconds) {
        redisTemplate.opsForValue().set(key, value, expireSeconds, TimeUnit.SECONDS);
        localCache.put(key, value);
    }
}



































