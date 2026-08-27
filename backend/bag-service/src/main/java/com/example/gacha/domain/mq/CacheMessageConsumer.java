package com.example.gacha.domain.mq;

import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Component
public class CacheMessageConsumer {
    
    private static final Logger log = LoggerFactory.getLogger(CacheMessageConsumer.class);
    private final RedisTemplate<String, Object> redisTemplate;
    private final ObjectMapper objectMapper;
    
    public CacheMessageConsumer(RedisTemplate<String, Object> redisTemplate, ObjectMapper objectMapper) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
    }
    
    @RabbitListener(queues = "bag-cache-queue")
    public void handleCacheMessage(CacheMessage message) {
        if ("SET".equals(message.getOperation())) {
            // RedisTemplate 的 value 序列化器是 StringRedisSerializer，只能处理 String。
            // 但 MQ 消费时 message.getValue() 可能是 ArrayList/Map 等非 String 对象
            // → 直接 set 会 ClassCastException: ArrayList cannot be cast to String
            // 修法：存之前先用 ObjectMapper 把任意类型 value 序列化成 JSON 字符串
            // 读取端拿到后手动 ObjectMapper.readValue 反序列化即可
            // （不动全局 RedisConfig，因为 Lua 脚本 + increment 依赖纯数字字符串格式）
            Object rawValue = message.getValue();
            String redisValue;
            if (rawValue instanceof String) {
                redisValue = (String) rawValue;
            } else {
                try {
                    redisValue = objectMapper.writeValueAsString(rawValue);
                } catch (Exception e) {
                    log.error("CacheMessage SET 序列化失败, key={}", message.getKey(), e);
                    return;
                }
            }
            redisTemplate.opsForValue().set(
                message.getKey(), redisValue,
                message.getExpireSeconds(), java.util.concurrent.TimeUnit.SECONDS);
        } else if ("DELETE".equals(message.getOperation())) {
            // 删除缓存
            redisTemplate.delete(message.getKey());
        }
    }
}