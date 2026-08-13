package com.example.gacha.domain.entity;

import java.time.LocalDateTime;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UserCharacter {
    private Long id;
    private Long userId;
    private Long characterId;
    private Integer level;
    private Integer experience;
    private Integer evolutionLevel;
    private Integer friendship;
    private Integer power;
    private LocalDateTime obtainedTime;
    private LocalDateTime updatedTime;
}
