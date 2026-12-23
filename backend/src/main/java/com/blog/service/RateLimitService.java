package com.blog.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

/** 基于 Redis 的匿名访客频率限制；Redis 不可用时仅告警不阻断 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RateLimitService {

    private final RedisTemplate<String, Object> redisTemplate;

    public void check(String keyPrefix, String clientKey, int maxCount, long windowSeconds, String message) {
        String key = keyPrefix + (clientKey == null || clientKey.isBlank() ? "unknown" : clientKey);
        try {
            Long count = redisTemplate.opsForValue().increment(key);
            if (count != null && count == 1L) {
                redisTemplate.expire(key, windowSeconds, TimeUnit.SECONDS);
            }
            if (count != null && count > maxCount) {
                throw new IllegalArgumentException(message);
            }
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            log.warn("限流检查失败，Redis 可能不可用: {}", e.getMessage());
        }
    }
}
