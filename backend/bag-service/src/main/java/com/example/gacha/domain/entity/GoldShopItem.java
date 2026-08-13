package com.example.gacha.domain.entity;

import lombok.Data;

@Data
public class GoldShopItem {

    private Long id;
    private Long itemId;
    private Integer seckillPrice;
    private Integer quantity;
    private Integer isBound;
}