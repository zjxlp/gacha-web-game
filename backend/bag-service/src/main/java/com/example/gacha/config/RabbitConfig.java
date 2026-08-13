package com.example.gacha.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;

@Configuration
public class RabbitConfig {
    
    // 背包变化队列 - 当背包物品发生变化时发送消息
    public static final String BAG_CHANGE_QUEUE = "bag-change-queue";
    
    // 物品获取队列 - 当用户获得新物品时发送消息
    public static final String ITEM_OBTAIN_QUEUE = "item-obtain-queue";
    
    // 物品使用队列 - 当用户使用物品时发送消息
    public static final String ITEM_USE_QUEUE = "item-use-queue";

    // 缓存操作交换机
    public static final String BAG_CACHE_EXCHANGE = "bag-cache-exchange";
    // 缓存操作队列
    public static final String BAG_CACHE_QUEUE = "bag-cache-queue";

    // 新增常量
    public static final String GOLD_SHOP_EXCHANGE = "gold.shop.exchange";// 金币商店交换机
    public static final String GOLD_SHOP_PURCHASE_QUEUE = "gold.shop.purchase.queue";// 金币商店购买队列

    // 新增交换机和队列的绑定
    // 金币商店购买队列绑定到金币商店交换机
    @Bean
    public DirectExchange goldShopExchange() {// 金币商店交换机
        return new DirectExchange(GOLD_SHOP_EXCHANGE, true, false);
    }

    @Bean
    public Queue goldShopPurchaseQueue() {// 金币商店购买队列
        return new Queue(GOLD_SHOP_PURCHASE_QUEUE, true);
    }

    @Bean
    public Binding goldShopPurchaseBinding() {// 金币商店购买队列绑定到金币商店交换机
        return BindingBuilder.bind(goldShopPurchaseQueue())
        .to(goldShopExchange())
        .with("gold.shop.purchase");  // routing key
    }   

    @Bean
    public Jackson2JsonMessageConverter jsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }   

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(jsonMessageConverter());
        return template;
    }
    
    @Bean
    public SimpleRabbitListenerContainerFactory rabbitListenerContainerFactory(
        ConnectionFactory connectionFactory) {
        SimpleRabbitListenerContainerFactory factory = new SimpleRabbitListenerContainerFactory();
        factory.setConnectionFactory(connectionFactory);
        factory.setMessageConverter(jsonMessageConverter());
        return factory;
    }

    @Bean
    public DirectExchange bagCacheExchange() {
        return new DirectExchange(BAG_CACHE_EXCHANGE, true, false);
    }

    @Bean
    public Queue bagCacheQueue() {
        return new Queue(BAG_CACHE_QUEUE, true);
    }

    @Bean
    public Binding bagCacheBinding() {
        return BindingBuilder.bind(bagCacheQueue())
            .to(bagCacheExchange())
            .with("bag.cache.set");  // 绑定 routing key
    }   

    @Bean
    public Queue bagChangeQueue() {
        // durable: true - 队列持久化，重启后不丢失
        return new Queue(BAG_CHANGE_QUEUE, true);
    }

    @Bean
    public Queue itemObtainQueue() {
        return new Queue(ITEM_OBTAIN_QUEUE, true);
    }

    @Bean
    public Queue itemUseQueue() {
        return new Queue(ITEM_USE_QUEUE, true);
    }
}