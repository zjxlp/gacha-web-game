package com.example.gacha.domain.entity;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class ItemDef {
    
    private Long id;
    private String name;
    private String description;
    private Integer itemType;
    private Integer rarity;
    private String iconUrl;
    private Integer maxStack;
    private Integer isBound;
    private Integer price;
    private String extraData;
    private LocalDateTime createdTime;
    private LocalDateTime updatedTime;
}