package com.bdthang.comment.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

@Service
@Slf4j
public class RedisService {

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    /**
     * Generic get method với type
     */
    public <T> T get(String key, Class<T> type) {
        try {
            Object value = redisTemplate.opsForValue().get(key);
            if (value == null) {
                return null;
            }
            if (type.isInstance(value)) {
                return type.cast(value);
            }
            // Convert from LinkedHashMap to target type
            String json = objectMapper.writeValueAsString(value);
            return objectMapper.readValue(json, type);
        } catch (Exception e) {
            log.error("Error getting value from Redis: {}", key, e);
            return null;
        }
    }

    /**
     * Generic set method
     */
    public void set(String key, Object value, long ttlSeconds) {
        try {
            redisTemplate.opsForValue().set(key, value, ttlSeconds, TimeUnit.SECONDS);
        } catch (Exception e) {
            log.error("Error setting value in Redis: {}", key, e);
        }
    }

    /**
     * Increment counter và return giá trị mới
     */
    public Long increment(String key) {
        try {
            Long value = redisTemplate.opsForValue().increment(key, 1);
            redisTemplate.expire(key, 1, TimeUnit.HOURS);
            return value;
        } catch (Exception e) {
            log.error("Error incrementing key: {}", key, e);
            return 0L;
        }
    }

    /**
     * Decrement counter
     */
    public Long decrement(String key) {
        try {
            Long value = redisTemplate.opsForValue().decrement(key, 1);
            return value;
        } catch (Exception e) {
            log.error("Error decrementing key: {}", key, e);
            return 0L;
        }
    }

    /**
     * Delete key
     */
    public void delete(String key) {
        try {
            redisTemplate.delete(key);
        } catch (Exception e) {
            log.error("Error deleting key: {}", key, e);
        }
    }
}
