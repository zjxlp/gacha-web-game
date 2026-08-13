package com.example.gacha.controller;


import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.http.ResponseEntity;
import java.util.List;
import java.util.Map;

import com.example.gacha.annotation.Idempotent;
import com.example.gacha.domain.dto.GoldShopItemDTO;
import com.example.gacha.domain.dto.goldShop.BuyDTO;
import com.example.gacha.service.shop.gold.GoldShopService;


@RestController
@RequestMapping("/api/bag/gold/shop")
public class GoldShopController {

    //金币商店服务，final类型，防止被修改，必须在构造完成前赋值
    private final GoldShopService goldShopService;

    // 构造函数，注入金币商店服务
    public GoldShopController(GoldShopService goldShopService) {
        this.goldShopService = goldShopService;
    }

    // 获取金币商店物品
    @GetMapping("/get")
    public ResponseEntity<List<GoldShopItemDTO>> getGoldShopItems() {
        return ResponseEntity.ok(goldShopService.getGoldShopItems());
    }

    @Idempotent(key = "idempotent:", expireTime = 10, message = "请勿重复提交")
    @PostMapping("/buy")
    public ResponseEntity<Map<String, Object>> buyItem(
        @RequestBody BuyDTO buyDTO,
        @RequestAttribute("userId") String userId) {
        
        int success = goldShopService.purchase(buyDTO, userId);
        if (success==0) {
            return ResponseEntity.ok(Map.of("success", true, "message", "购买成功"));
        } else {
            return ResponseEntity.ok(Map.of("defeat", true, "message", "购买失败"));
        }
    }
}
