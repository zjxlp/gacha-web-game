package com.example.gacha.domain.entity;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class SeckillOrder {

    private Long id;
    private Long userId;
    private Long goodsId;
    private Integer seckillPrice;
    private Integer originalPrice;
    private String status;
    private String payStatus;
    private LocalDateTime createTime;
    private LocalDateTime payTime;
    private LocalDateTime cancelTime;
    private LocalDateTime refundTime;
    private Integer version;
    private String remark;
}