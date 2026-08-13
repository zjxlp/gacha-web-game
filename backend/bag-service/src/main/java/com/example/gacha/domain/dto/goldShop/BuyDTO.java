package com.example.gacha.domain.dto.goldShop;

// import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.Data;

@Data
public class BuyDTO {
    private Long itemId;
    private Integer price;
    // @JsonProperty("uuid")  // ← 加这行，明确告诉 Jackson 字段名
    private String uuid;  // 改成小
}