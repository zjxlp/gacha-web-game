package com.example.gacha.domain.entity;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class SeckillTxLog {

    private String bizId;
    private Long orderId;
    private String status;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}