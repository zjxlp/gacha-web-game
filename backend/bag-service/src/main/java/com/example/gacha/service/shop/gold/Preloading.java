package com.example.gacha.service.shop.gold;


import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;

import com.example.gacha.mapper.GoldShopItemMapper;
import com.example.gacha.domain.dto.GoldShopItemDTO;
import com.example.gacha.domain.entity.GoldShopItem;
import com.example.gacha.domain.entity.ItemDef;
import com.example.gacha.mapper.ItemDefMapper;



@Component
public class Preloading {
    
    // 获取日志记录器
    private static final Logger log = LoggerFactory.getLogger(Preloading.class);

    private static final String DETAIL_KEY_PREFIX = "item:detail:";
    private static final String DETAIL_KEY_STOCK = "item:stock:";
    private final ObjectMapper objectMapper;
    private final GoldShopItemMapper goldShopItemMapper;
    private final ItemDefMapper itemDefMapper;
    private final ItemBloomFilter itemBloomFilter;
    private final RedisTemplate<String, Object> redisTemplate;

    // 构造函数
    public Preloading(ObjectMapper objectMapper, RedisTemplate<String, Object> redisTemplate, GoldShopItemMapper goldShopItemMapper, ItemDefMapper itemDefMapper, ItemBloomFilter itemBloomFilter
    ) {
        this.objectMapper = objectMapper;
        this.redisTemplate = redisTemplate;
        this.goldShopItemMapper = goldShopItemMapper;
        this.itemDefMapper = itemDefMapper;
        this.itemBloomFilter = itemBloomFilter;
    }

    public List<GoldShopItemDTO> getGoldShopItems() {
        List<GoldShopItemDTO> goldShopItemDTO = new ArrayList<>();
        List<GoldShopItem> goldShopItemEntity = goldShopItemMapper.findAll();

        for (GoldShopItem item : goldShopItemEntity) {
            GoldShopItemDTO TempDTO = new GoldShopItemDTO();
            ItemDef itemDef = itemDefMapper.findById(item.getItemId());

            // TempDTO.setId(item.getId());
            TempDTO.setItemId(item.getItemId());
            TempDTO.setPrice(item.getSeckillPrice());
            TempDTO.setQuantity(item.getQuantity());
            // TempDTO.setSold((int) (item.getQuantity() * 0.3));
            TempDTO.setName(itemDef != null ? itemDef.getName() : "未知物品");
            TempDTO.setIcon(itemDef != null ? itemDef.getIconUrl() : "🧪");
            TempDTO.setOriginalPrice(itemDef != null ? itemDef.getPrice() : item.getSeckillPrice());
            TempDTO.setDescription(itemDef != null ? itemDef.getDescription() : "");
            
            goldShopItemDTO.add(TempDTO);
        }
        return goldShopItemDTO;
    }

    // 预加载数据
    @PostConstruct 
    public void preloadData() {
        log.info("开始预加载数据");
        List<GoldShopItemDTO> items = getGoldShopItems();
        if (items == null || items.isEmpty()) {
            log.warn("金币商店无商品，跳过预加载");
            return;
        }

        long start = System.currentTimeMillis();

        try {
            // 2. 使用 Pipeline 批量写入 Redis
            redisTemplate.executePipelined((RedisCallback<Object>) connection -> {
                for (GoldShopItemDTO item : items) {
                        String detailKey = DETAIL_KEY_PREFIX + item.getItemId();  // item:detail:1
                        String stockKey = DETAIL_KEY_STOCK + item.getItemId();      // item:stock:1
                    try {
                        String json = objectMapper.writeValueAsString(item);
                        connection.stringCommands().set(
                            detailKey.getBytes(StandardCharsets.UTF_8),
                            json.getBytes(StandardCharsets.UTF_8)
                        );
                        connection.stringCommands().set(
                            stockKey.getBytes(StandardCharsets.UTF_8),
                            String.valueOf(item.getQuantity()).getBytes(StandardCharsets.UTF_8)
                        );
                        // 3. 将商品id信息存入布隆过滤器
                        itemBloomFilter.add(item.getItemId());
                    } catch (Exception e) {
                        log.error("序列化失败，商品ID: {}", item.getItemId(), e);
                    }
                }
                return null;
            });

            long cost = System.currentTimeMillis() - start;
            log.info("预加载完成，共 {} 条，耗时 {} ms", items.size(), cost);

        } catch (Exception e) {
            log.error("Pipeline 批量加载失败", e);
        }
    }
}
