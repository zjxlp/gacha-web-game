package com.example.gacha.controller;

import com.example.gacha.mapper.AppUserMapper;
import org.springframework.web.bind.annotation.*;
import java.util.HashMap;
import java.util.Map;

/**
 * 服务间内部接口：bag-service / gateway 不路由
 * 只能在 Docker 内网里通过 http://auth-service:8081 直接调用
 */
@RestController
@RequestMapping("/internal/gold")
public class InternalGoldController {

    private final AppUserMapper appUserMapper;

    public InternalGoldController(AppUserMapper appUserMapper) {
        this.appUserMapper = appUserMapper;
    }

    /** 原子扣金币（where gold >= price，0 行 = 金币不足）*/
    @PostMapping("/deduct")
    public Map<String, Object> deduct(@RequestBody Map<String, Object> body) {
        Map<String, Object> resp = new HashMap<>();
        Long userId = body.get("userId") == null ? null : Long.valueOf(body.get("userId").toString());
        Integer price = body.get("price") == null ? null : Integer.valueOf(body.get("price").toString());
        if (userId == null || price == null || price < 0) {
            resp.put("ok", false);
            resp.put("code", 9);
            resp.put("reason", "参数错误");
            return resp;
        }
        int aff = appUserMapper.deductGold(userId, price);
        if (aff <= 0) {
            resp.put("ok", false);
            resp.put("code", 5);
            resp.put("reason", "金币不足");
            Long cur = appUserMapper.getGoldById(userId);
            resp.put("current_gold", cur == null ? 0 : cur.intValue());
            return resp;
        }
        Long after = appUserMapper.getGoldById(userId);
        resp.put("ok", true);
        resp.put("new_balance", after == null ? 0 : after.intValue());
        return resp;
    }

    /**
     * Saga 补偿：加金币（扣了金币但写背包/订单失败时原路退回）
     * 和 deduct 对称，amount>0 就是加金币；也可用于充值/发邮件奖励到账
     */
    @PostMapping("/add")
    public Map<String, Object> add(@RequestBody Map<String, Object> body) {
        Map<String, Object> resp = new HashMap<>();
        Long userId = body.get("userId") == null ? null : Long.valueOf(body.get("userId").toString());
        Integer amount = body.get("amount") == null ? null : Integer.valueOf(body.get("amount").toString());
        if (userId == null || amount == null) {
            resp.put("ok", false);
            resp.put("code", 9);
            resp.put("reason", "参数错误");
            return resp;
        }
        // amount 允许负数（等于扣金币），上层决定；这里只做原子加
        int aff = appUserMapper.addGold(userId, amount);
        if (aff <= 0) {
            resp.put("ok", false);
            resp.put("code", 4);
            resp.put("reason", "用户不存在");
            return resp;
        }
        Long after = appUserMapper.getGoldById(userId);
        resp.put("ok", true);
        resp.put("new_balance", after == null ? 0 : after.intValue());
        resp.put("refunded_amount", amount);
        return resp;
    }

    /** 查余额 */
    @GetMapping("/{userId}")
    public Map<String, Object> getGold(@PathVariable Long userId) {
        Map<String, Object> resp = new HashMap<>();
        Long gold = appUserMapper.getGoldById(userId);
        resp.put("gold", gold == null ? 0 : gold.intValue());
        return resp;
    }
}
