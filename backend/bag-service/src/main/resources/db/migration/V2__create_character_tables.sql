-- 创建表
CREATE TABLE IF NOT EXISTS `character_def` (
    `character_id` BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '角色ID',
    `name` VARCHAR(100) NOT NULL COMMENT '角色名称',
    `rarity` INT DEFAULT 1 COMMENT '稀有度（1-5星）',
    `element` VARCHAR(50) COMMENT '元素属性（风/火/水/雷/岩/冰/草）',
    `attack` INT DEFAULT 1 COMMENT '攻击力',
    `defense` INT DEFAULT 1 COMMENT '防御力',
    `hp` INT DEFAULT 1 COMMENT '生命值',
    `skill_desc` TEXT COMMENT '技能描述',
    `extra_data` TEXT COMMENT '额外数据',
    `icon_url` VARCHAR(500) COMMENT '头像URL',
    `character_1_url` VARCHAR(500) COMMENT '角色模型URL',
    `obtained` BOOLEAN DEFAULT FALSE COMMENT '是否可获得',
    `created_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY `uk_name` (`name`),
    INDEX `idx_element` (`element`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色定义表';

-- 创建表
CREATE TABLE IF NOT EXISTS `character_user` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '记录序号',
    `user_id` BIGINT UNSIGNED NOT NULL COMMENT '用户ID',
    `character_id` BIGINT NOT NULL COMMENT '角色ID',
    `level` INT DEFAULT 1 COMMENT '角色等级',
    `experience` INT DEFAULT 0 COMMENT '经验值',
    `evolution_level` INT DEFAULT 0 COMMENT '进化等级',
    `friendship` INT DEFAULT 0 COMMENT '好感度',
    `power` INT DEFAULT 0 COMMENT '战力',
    `obtained_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '获得时间',
    `updated_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    FOREIGN KEY (`character_id`) REFERENCES `character_def`(`character_id`),
    UNIQUE KEY `uk_user_character` (`user_id`, `character_id`),
    INDEX `idx_character_id` (`character_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户角色表';

-- 创建表
CREATE TABLE IF NOT EXISTS `character_log` (
    `character_log_id` BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '日志ID',
    `user_id` BIGINT UNSIGNED NOT NULL COMMENT '用户ID',
    `character_id` BIGINT COMMENT '角色ID（获得/升级时记录）',
    `operation_type` VARCHAR(50) NOT NULL COMMENT '操作类型（OBTAIN-获得, LEVEL_UP-升级, CONSTELLATION-进化, SKILL_UP-技能升级）',
    `detail` TEXT COMMENT '操作详情',
    `before_value` VARCHAR(255) COMMENT '操作前数值',
    `after_value` VARCHAR(255) COMMENT '操作后数值',
    `created_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '操作时间',
    FOREIGN KEY (`character_id`) REFERENCES `character_def`(`character_id`),
    INDEX `idx_user_id` (`user_id`),
    INDEX `idx_character_id` (`character_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色操作日志表';
