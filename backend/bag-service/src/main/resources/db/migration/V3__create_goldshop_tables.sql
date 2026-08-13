CREATE TABLE IF NOT EXISTS `gold_shop_items` (
    `id` BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY COMMENT '记录ID',
    `item_id` BIGINT UNSIGNED NOT NULL COMMENT '物品定义ID',
    `seckill_price` int NOT NULL COMMENT '秒杀实付价',
    `quantity` INT NOT NULL COMMENT '数量',
    `is_bound` TINYINT NOT NULL DEFAULT 0 COMMENT '是否绑定: 0-否, 1-是',
    INDEX `idx_item_id` (`item_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `gold_shop_order` (
  `id` bigint NOT NULL COMMENT '雪花订单号',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `item_id` bigint NOT NULL COMMENT '秒杀商品ID',
  `price` int NOT NULL COMMENT '秒杀实付价',
  `status` varchar(16) NOT NULL DEFAULT 'INIT' COMMENT '订单状态：INIT初始化/PAID已支付/CANCEL已取消/REFUND已退款',
  PRIMARY KEY (`id`),
  KEY idx_uid_item (`user_id`,`item_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='秒杀订单主表';

CREATE TABLE IF NOT EXISTS `gold_shop_log` (
  `biz_id` varchar(64) NOT NULL COMMENT '事务唯一ID(消息bizId)',
  `order_id` bigint NOT NULL COMMENT '关联订单号',
  `status` varchar(16) NOT NULL DEFAULT 'INIT' COMMENT 'INIT事务执行中/SUCCESS成功/FAIL失败',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`biz_id`),
  KEY idx_order_id (`order_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='秒杀事务消息本地日志';