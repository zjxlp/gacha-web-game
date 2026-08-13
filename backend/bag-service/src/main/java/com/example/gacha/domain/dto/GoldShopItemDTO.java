package com.example.gacha.domain.dto;

import java.io.Serializable;
import lombok.Data;
import lombok.Builder;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GoldShopItemDTO implements Serializable {
    
    private static final long serialVersionUID = 1L;
    
    // private Long id;
    private Long itemId;
    private String name;
    private String icon;
    private Integer price;
    private Integer originalPrice;
    private String description;
    // private Integer sold;
    private Integer quantity;
}