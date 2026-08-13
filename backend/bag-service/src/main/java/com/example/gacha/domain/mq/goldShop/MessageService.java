package com.example.gacha.domain.mq.goldShop;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

@Service
public class MessageService {

    private final RabbitTemplate rabbitTemplate;

    public MessageService(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    @Async  // 异步执行，调用后立即返回，不等待
    public void sendPurchaseMessage(Long userId, Long itemId) {
        Map<String, Object> message = new HashMap<>();
        message.put("userId", userId);
        message.put("itemId", itemId);
        
        rabbitTemplate.convertAndSend(
            "gold.shop.exchange",      // exchange
            "gold.shop.purchase",      // routingKey
            message                    // 消息内容
        );
    }
}