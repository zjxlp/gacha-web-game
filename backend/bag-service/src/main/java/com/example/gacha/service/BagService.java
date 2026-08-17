package com.example.gacha.service;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import com.example.gacha.domain.dto.BagItemDTO;
import com.example.gacha.domain.entity.ItemDef;
import com.example.gacha.domain.entity.UserBag;
import com.example.gacha.domain.mq.CacheMessage;
import com.example.gacha.mapper.ItemDefMapper;
import com.example.gacha.mapper.UserBagMapper;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.stereotype.Service;
import org.springframework.data.redis.core.RedisTemplate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
@Transactional
public class BagService {

    private final UserBagMapper userBagMapper;
    private final ItemDefMapper itemDefMapper;
    private final RedisTemplate<String, Object> redisTemplate;
    private final RabbitTemplate rabbitTemplate;

    public BagService(UserBagMapper userBagMapper, ItemDefMapper itemDefMapper, RedisTemplate<String, Object> redisTemplate, RabbitTemplate rabbitTemplate) {
        this.userBagMapper = userBagMapper;
        this.itemDefMapper = itemDefMapper;
        this.redisTemplate = redisTemplate;
        this.rabbitTemplate = rabbitTemplate;
    }

    private String getBagKey(Long userId) {
        return "userBag:" + userId;
    }

    @Transactional(readOnly = true)
    public List<BagItemDTO> getUserBag(Long userId) {
        //采用旁路缓存，先查缓存，再查数据库，最后缓存结果
        //redis当中储存为打开背包的在线用户背包物品数据，过期时间为1小时，第一次打开必定从mysql当中读取
        //读取mysql后将其存入redis缓存当中，后续直接从缓存当中读取即可

        //当前用户id作为缓存key
        String bagKey = getBagKey(userId);

        //先从缓存当中读取
        @SuppressWarnings("unchecked")
        List<BagItemDTO> cached = (List<BagItemDTO>)redisTemplate.opsForValue().get(bagKey);
        if (cached != null) {
            System.out.println("从缓存当中读取背包数据：" + cached);
            return cached;
        }
        
        //缓存未命中，从mysql数据库当中读取数据
        List<UserBag> userBags = userBagMapper.findByUserId(userId);
        //将userBag转换为BagItemDTO，result用来缓存返回前端的数据
        List<BagItemDTO> result = new ArrayList<>();
        //
        //DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        System.out.println("查询背包数据：" + userBags);
        for (UserBag ub : userBags) {
            BagItemDTO dto = new BagItemDTO();
            ItemDef itemDef = itemDefMapper.findById(ub.getItemId());

            dto.setId(ub.getId());
            dto.setUserId(ub.getUserId());
            dto.setItemId(ub.getItemId());
            dto.setQuantity(ub.getQuantity());
            dto.setIsBound(ub.getIsBound());
            // dto.setObtainedTime(ub.getObtainedTime().format(formatter));
            
            if(itemDef != null) {
                dto.setName(itemDef.getName());
                dto.setIconUrl(itemDef.getIconUrl());
                dto.setRarity(itemDef.getRarity());
                dto.setItemType(itemDef.getItemType());
                dto.setDescription(itemDef.getDescription());
                dto.setExtraData(itemDef.getExtraData());
            }
            
            result.add(dto);
        }
        
        // 写入 Redis，设置1小时过期
    if (!result.isEmpty()) {
        try{
            rabbitTemplate.convertAndSend("bag-cache-exchange", "bag.cache.set",
                new CacheMessage(bagKey, result, 3600));            
        } catch (Exception e) {
            System.out.println("写入缓存失败：" + e.getMessage());
        }
    }
        
        return result;
    }

    // public UserBag addItem(Long userId, Long itemId, int quantity) {
    //     UserBag existingItems = userBagMapper.findByUserIdAndItemId(userId, itemId);
    //     UserBag userBag;
    //     if (existingItems != null) {
    //         userBag = existingItems;
    //         userBag.setQuantity(userBag.getQuantity() + quantity);
    //     } else {
    //         userBag = new UserBag();
    //         userBag.setUserId(userId);
    //         userBag.setItemId(itemId);
    //         userBag.setQuantity(quantity);
    //         userBag.setIsBound(0);
    //         userBag.setObtainedTime(LocalDateTime.now());
    //     }
    //     userBagMapper.insert(userBag);
    //     return userBag;
    // }

    // public UserBag removeItem(Long userId, Long itemId, int quantity) {
    //     UserBag existingItems = userBagMapper.findByUserIdAndItemId(userId, itemId);
        
    //     if (existingItems == null) {
    //         return null;
    //     }
        
    //     UserBag userBag = existingItems;
    //     if (userBag.getQuantity() < quantity) {
    //         return null;
    //     }
        
    //     userBag.setQuantity(userBag.getQuantity() - quantity);
        
    //     if (userBag.getQuantity() <= 0) {
    //         userBagMapper.delete(userId);
    //         return null;
    //     }
    //     userBagMapper.updateQuantity(userId, itemId, userBag.getQuantity());
    //     return userBag;
    // }

    // public boolean useItem(Long userId, Long itemId, int quantity) {
    //     UserBag result = removeItem(userId, itemId, quantity);
    //     return result != null || getItemQuantity(userId, itemId) >= 0;
    // }

    // @Transactional(readOnly = true)
    // public int getItemQuantity(Long userId, Long itemId) {
    //     UserBag existingItems = userBagMapper.findByUserIdAndItemId(userId, itemId);
    //     if (existingItems == null) {
    //         return 0;
    //     }
    //     return existingItems.getQuantity();
    // }
}
