package com.example.gacha.domain.dto;

import lombok.Data;
import lombok.Builder;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import java.io.Serializable;


@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SeckillOrderDTO implements Serializable {
    private Long id;
    private Long userId;
    private Long goodsId;
    private Integer seckillPrice;
    private Integer originalPrice;
    private String status;
    private String payStatus;
    private String createTime;
}