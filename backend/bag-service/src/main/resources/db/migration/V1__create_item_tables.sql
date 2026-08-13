CREATE TABLE IF NOT EXISTS `item_def` (
    `id` BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY COMMENT '物品ID',
    `name` VARCHAR(100) NOT NULL COMMENT '物品名称',
    `description` TEXT COMMENT '物品描述',
    `item_type` TINYINT NOT NULL COMMENT '物品类型: 1-承载物, 3-消耗品, 4-材料, 5-道具',
    `rarity` TINYINT NOT NULL COMMENT '稀有度: 1-凡俗, 2-异兆, 3-邪蕴, 4-妄念, 5-孽缘, 6-无相',
    `icon_url` VARCHAR(255) COMMENT '图标URL',
    `max_stack` INT NOT NULL COMMENT '最大堆叠数量',
    `is_bound` TINYINT NOT NULL DEFAULT 0 COMMENT '是否绑定: 0-否, 1-是',
    `price` INT UNSIGNED COMMENT '出售价格(金币)',
    `extra_data` JSON COMMENT '额外属性(JSON格式:攻击力、防御力等)',
    `created_time` DATETIME NOT NULL COMMENT '创建时间',
    `updated_time` DATETIME NOT NULL COMMENT '更新时间',
    INDEX `idx_item_type` (`item_type`),
    INDEX `idx_rarity` (`rarity`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `user_bag` (
    `id` BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY COMMENT '记录ID',
    `user_id` BIGINT UNSIGNED NOT NULL COMMENT '用户ID',
    `item_id` BIGINT UNSIGNED NOT NULL COMMENT '物品定义ID',
    `quantity` INT NOT NULL COMMENT '数量',
    `is_bound` TINYINT NOT NULL DEFAULT 0 COMMENT '是否绑定: 0-否, 1-是',
    `obtained_time` DATETIME COMMENT '获得时间',
    `extra_data` JSON COMMENT '个体属性(如:强化等级、耐久度、附魔等)',
    INDEX `idx_user_id` (`user_id`),
    INDEX `idx_item_id` (`item_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `item_log` (
    `id` BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY COMMENT '流水ID',
    `user_id` BIGINT UNSIGNED NOT NULL COMMENT '用户ID',
    `item_id` BIGINT UNSIGNED COMMENT '物品定义ID',
    `action_type` TINYINT NOT NULL COMMENT '操作类型: 1-获得, 2-消耗, 3-使用, 4-丢弃, 5-交易',
    `quantity` INT NOT NULL COMMENT '数量(正数获得,负数消耗)',
    `before_quantity` INT COMMENT '操作前数量',
    `after_quantity` INT COMMENT '操作后数量',
    `source_type` TINYINT COMMENT '来源类型: 1-打怪, 2-任务, 3-商城, 4-交易, 5-邮件',
    `source_id` BIGINT COMMENT '来源ID(如:任务ID、交易订单ID)',
    `extra_data` JSON COMMENT '扩展信息(如:强化等级变化)',
    `ip_address` VARCHAR(45) COMMENT '操作IP',
    `created_time` DATETIME NOT NULL COMMENT '创建时间',
    INDEX `idx_log_user_id` (`user_id`),
    INDEX `idx_action_type` (`action_type`),
    INDEX `idx_created_time` (`created_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;