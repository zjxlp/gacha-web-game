package com.example.gacha.service.shop.gold;

import java.util.List;
import java.util.ArrayList;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.core.io.ClassPathResource;
import java.util.Collections;
import java.time.Duration;

import com.example.gacha.domain.dto.GoldShopItemDTO;
import com.example.gacha.domain.dto.goldShop.BuyDTO;
import com.example.gacha.domain.entity.ItemDef;
import com.example.gacha.domain.entity.GoldShopItem;
import com.example.gacha.mapper.GoldShopItemMapper;
import com.example.gacha.mapper.ItemDefMapper;
import com.example.gacha.domain.mq.goldShop.MessageService;
import com.example.gacha.domain.entity.goldShop.GoldShopOrderEntity;



@Service
public class GoldShopService {
    private final GoldShopItemMapper goldShopItemMapper;
    private final ItemDefMapper itemDefMapper;
    private final ItemBloomFilter itemBloomFilter;
    private final RedisTemplate<String, Object> redisTemplate;
    private final DefaultRedisScript<Long> deductStockScript;
    private final MessageService messageService;

    
    public GoldShopService(GoldShopItemMapper goldShopItemMapper, ItemDefMapper itemDefMapper, ItemBloomFilter itemBloomFilter, RedisTemplate<String, Object> redisTemplate, MessageService messageService) {
        
        this.goldShopItemMapper = goldShopItemMapper;
        this.itemDefMapper = itemDefMapper;
        this.itemBloomFilter = itemBloomFilter;
        this.redisTemplate = redisTemplate;
        this.messageService = messageService;

            this.deductStockScript = new DefaultRedisScript<>();
            this.deductStockScript.setLocation(new ClassPathResource("scripts/deduct_stock.lua"));
            this.deductStockScript.setResultType(Long.class);
    }

    public List<GoldShopItemDTO> getGoldShopItems() {
        List<GoldShopItemDTO> goldShopItemDTO = new ArrayList<>();
        List<GoldShopItem> goldShopItemEntity = goldShopItemMapper.findAll();

        for (GoldShopItem item : goldShopItemEntity) {
            GoldShopItemDTO TempDTO = new GoldShopItemDTO();
            ItemDef itemDef = itemDefMapper.findById(item.getItemId());

            TempDTO.setItemId(item.getItemId());
            TempDTO.setPrice(item.getSeckillPrice());
            TempDTO.setQuantity(item.getQuantity());
            TempDTO.setName(itemDef != null ? itemDef.getName() : "未知物品");
            TempDTO.setIcon(itemDef != null ? itemDef.getIconUrl() : "🧪");
            TempDTO.setOriginalPrice(itemDef != null ? itemDef.getPrice() : item.getSeckillPrice());
            TempDTO.setDescription(itemDef != null ? itemDef.getDescription() : "");
            
            goldShopItemDTO.add(TempDTO);
        }
        return goldShopItemDTO;
    }

    //防御性兜底，防止redis故障，从mysql当中取回商品详情
    public void getFromMySQL(Long itemId) {
        String lockKey = "lock:item:" + itemId;
    
        // 1. 尝试加锁（设置过期时间防止死锁）
        Boolean locked = redisTemplate.opsForValue()
            .setIfAbsent(lockKey, "1", Duration.ofSeconds(10));
    
        if (Boolean.TRUE.equals(locked)) {
            try {
            // 2. 双重检查：拿到锁后再查一次 Redis
                String itemKey = "item:stock:" + itemId;
                Object stock = redisTemplate.opsForValue().get(itemKey);
                if (stock != null) {
                    return; // 其他线程已经回写好了
                }
            
                // 3. 从 MySQL 查询
                long item = goldShopItemMapper.getStock(itemId);
                if (item != 0L) {
                    // 4. 回写 Redis
                    redisTemplate.opsForValue().set(itemKey, item);
                }
            } finally {
                // 5. 释放锁
                redisTemplate.delete(lockKey);
            }
        } else {

                // 没拿到锁，不 sleep，直接短暂自旋查几次 Redis
                String itemKey = "item:stock:" + itemId;
                for (int i = 0; i < 3; i++) {
                Object stock = redisTemplate.opsForValue().get(itemKey);
                if (stock != null) return;
                try { Thread.sleep(10); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
                }
                // 还是空，走降级直接查 MySQL
                long item = goldShopItemMapper.getStock(itemId);
                if (item != 0L) redisTemplate.opsForValue().set(itemKey, item);

            // // 没拿到锁，等待后重试 Redis
            // try {
            //     Thread.sleep(100);
            //     String itemKey = "item:stock:" + itemId;
            //     Object stock = redisTemplate.opsForValue().get(itemKey);
            //     if (stock == null) {
            //         // 重试一次还是空，直接查 MySQL（降级）
            //         long item = goldShopItemMapper.getStock(itemId);
            //         if (item != 0L) {
            //             redisTemplate.opsForValue().set("item:stock:" + itemId, item);
            //         }
            //     }
            // } catch (InterruptedException e) {
            //     Thread.currentThread().interrupt();
            // }
        }
    }

    @Transactional  //保证数据库操作的原子性
    public int purchase(BuyDTO buyDTO, String userId) {
        if (!itemBloomFilter.mightContain(buyDTO.getItemId())) {
            return 1; // 商品不存在
        }
        String itemKey = "item:stock:" + buyDTO.getItemId();
        Long result = redisTemplate.execute(
            deductStockScript,
            Collections.singletonList(itemKey)
        );

        long orderId = System.currentTimeMillis() * 1000 + (int)(Math.random() * 1000);
    
        if ( result < 0) {
            getFromMySQL(buyDTO.getItemId());
            return 2;  // redis库存记录问题
        }

        if ( result == 0) {
            return 3;  // 库存不足
        }

        GoldShopOrderEntity order = new GoldShopOrderEntity();
        order.setId(orderId);
        order.setUserId(Long.parseLong(userId));
        order.setItemId(buyDTO.getItemId());
        order.setPrice(buyDTO.getPrice());
        order.setStatus("INIT");
        goldShopItemMapper.insert(order);

        try {
            messageService.sendPurchaseMessage(Long.parseLong(userId), buyDTO.getItemId());
        } catch (Exception e) {
            // log.error("解析商品缓存失败, key: {}", itemKey, e);
            return 4;  // 解析失败
        }
        return 0;
    }
}
