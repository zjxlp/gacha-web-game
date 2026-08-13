package com.example.gacha.domain.entity.goldShop;

import lombok.Data;

@Data
public class GoldShopOrderEntity {

    private Long id;
    private Long userId;
    private Long itemId;
    private Integer price;
    private String status;
}