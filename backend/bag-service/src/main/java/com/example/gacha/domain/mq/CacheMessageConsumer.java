package com.example.gacha.domain.mq;

// import com.example.gacha.domain.mq.CacheMessage;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

@Component
public class CacheMessageConsumer {
    
    private final RedisTemplate<String, Object> redisTemplate;
    
    public CacheMessageConsumer(RedisTemplate<String, Object> redisTemplate) {
        this.redisTemplate = redisTemplate;
    }
    
    @RabbitListener(queues = "bag-cache-queue")
    public void handleCacheMessage(CacheMessage message) {
        if ("SET".equals(message.getOperation())) {
            // 设置缓存
            redisTemplate.opsForValue().set(message.getKey(), message.getValue(), 
                message.getExpireSeconds(), java.util.concurrent.TimeUnit.SECONDS);
        } else if ("DELETE".equals(message.getOperation())) {
            // 删除缓存
            redisTemplate.delete(message.getKey());
        }
    }
}