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
import java.util.HashMap;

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

        Map<String, Object> purchaseResult = goldShopService.purchase(buyDTO, userId);
        int code = purchaseResult.get("code") != null ? ((Number) purchaseResult.get("code")).intValue() : -1;

        if (code == 0) {
            // 成功：全量返回扩展字段（gold_balance / bag_quantity / item_name），前端直接消费
            return ResponseEntity.ok(purchaseResult);
        }

        // 失败：统一 defeat=true + 对应 message（跟前端 goldShopContent.ts BuyResult.defeat 对齐）
        Map<String, Object> failResp = new HashMap<>(purchaseResult);
        failResp.put("defeat", true);
        failResp.putIfAbsent("success", false);
        // 把 code=1/2/3/4/5 映射成更友好的 message
        String msg = (String) failResp.get("message");
        if (msg == null || msg.isBlank()) {
            switch (code) {
                case 1: msg = "商品不存在或已下架"; break;
                case 2: msg = "系统繁忙，请稍后再试"; break;
                case 3: msg = "手慢啦，库存不足"; break;
                case 4: msg = "系统繁忙（消息队列异常）"; break;
                case 5: msg = "金币不足哦～"; break;
                default: msg = "购买失败"; break;
            }
            failResp.put("message", msg);
        }
        return ResponseEntity.ok(failResp);
    }
}
