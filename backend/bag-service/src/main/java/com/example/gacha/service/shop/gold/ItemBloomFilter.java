package com.example.gacha.service.shop.gold;

import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;
// import jakarta.annotation.PostConstruct;

@Component
public class ItemBloomFilter {

    private final RedisTemplate<String, Object> redisTemplate;
    // 位数组大小（1%误判率，10000元素约需 9586 位，取整 100000）
    private static final long BIT_SIZE = 100000L;
    // 哈希函数数量（1%误判率时最优为 7）
    private static final int HASH_COUNT = 7;

    private static final String BLOOM_KEY = "bloom:gold_shop_items";

    public ItemBloomFilter(RedisTemplate<String, Object> redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    private long[] getHashOffsets(Long itemId) {
        long[] offsets = new long[HASH_COUNT];
        long h1 = itemId.hashCode();
        long h2 = itemId.hashCode() * 0x9e3779b9L;
        for (int i = 0; i < HASH_COUNT; i++) {
            long hash = (h1 + i * h2) % BIT_SIZE;
            if (hash < 0) hash += BIT_SIZE;
            offsets[i] = hash;
        }
        return offsets;
    }   

    /**
     * 添加商品ID
     */
    public void add(Long itemId) {
        long[] offsets = getHashOffsets(itemId);
        for (long offset : offsets) {
            redisTemplate.opsForValue().setBit(BLOOM_KEY, offset, true);
        }
    }
    
    /**
     * 检查商品ID是否可能存在
     * @return true=可能存在，false=一定不存在
     */
    public boolean mightContain(Long itemId) {
        long[] offsets = getHashOffsets(itemId);
        for (long offset : offsets) {
            Boolean bit = redisTemplate.opsForValue().getBit(BLOOM_KEY, offset);
            if (!Boolean.TRUE.equals(bit)) {
                return false;
            }
        }
        return true;
    }
}