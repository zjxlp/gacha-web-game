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
public class CharacterDTO implements Serializable {
    //定义序列化版本号，MQ需要序列化，所以需要指定版本号
    private static final long serialVersionUID = 1L;

    private Long characterId;
    private Long userId;
    private String name;

    private Integer rarity;
    private String element;
    private Integer level;

    private Integer attack;
    private Integer defense;
    private Integer hp;
    private Integer experience;
    private Integer evolutionLevel;
    private Integer friendship;
    
    private String iconUrl;
    private String character1Url;

    private String skillDesc;
    private String extraData;

}
