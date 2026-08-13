package com.example.gacha.domain.mq.goldShop;

import com.example.gacha.config.RabbitConfig;
import com.example.gacha.mapper.GoldShopItemMapper;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class PurchaseMessageConsumer {

    private final GoldShopItemMapper goldShopItemMapper;

    public PurchaseMessageConsumer(GoldShopItemMapper goldShopItemMapper) {
        this.goldShopItemMapper = goldShopItemMapper;
    }

    @RabbitListener(queues = RabbitConfig.GOLD_SHOP_PURCHASE_QUEUE)
    public void handlePurchaseMessage(Map<String, Object> message) {
        Long itemId = ((Number) message.get("itemId")).longValue();

        // 只做一件事：扣减数据库库存
        goldShopItemMapper.decreaseStock(itemId);
    }
}
