package com.example.gacha.domain.entity;

import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CharacterDef {
    private Long characterId;
    private String name;
    private Integer rarity;
    private String element;
    private Integer attack;
    private Integer defense;
    private Integer hp;
    private String skillDesc;
    private String extraData;
    private String iconUrl;
    private String character1Url;
    private Boolean obtained;
    private LocalDateTime createdTime;
    private LocalDateTime updatedTime;
}
