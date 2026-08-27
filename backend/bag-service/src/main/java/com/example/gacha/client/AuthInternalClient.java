package com.example.gacha.client;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;
import java.util.HashMap;
import java.util.Map;

/**
 * 调 auth-service 的内部金币接口（服务间内网直连，不走 Gateway）
 * URL 同时写端口 :8081 兜底（即使 LoadBalancer 没生效，Docker 内置 DNS 解析 auth-service 也能通）
 */
@Component
public class AuthInternalClient {

    private static final Logger log = LoggerFactory.getLogger(AuthInternalClient.class);
    private static final String BASE = "http://auth-service:8081/internal/gold";

    private final RestTemplate restTemplate;

    public AuthInternalClient(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    /**
     * 原子扣金币
     * @return Map { ok:bool, new_balance:int, code:int, reason:string, current_gold:int }
     */
    @SuppressWarnings("unchecked")
    public Map<String, Object> deductGold(Long userId, Integer price) {
        try {
            Map<String, Object> body = new HashMap<>();
            body.put("userId", userId);
            body.put("price", price);
            Map<String, Object> resp = restTemplate.postForObject(
                BASE + "/deduct",
                body,
                Map.class
            );
            return resp != null ? resp : defaultNetworkError(null, "deductGold null resp", userId, price);
        } catch (Exception e) {
            return defaultNetworkError(e, "deductGold failed", userId, price);
        }
    }

    /**
     * 【Saga 补偿·原路退金币】
     * 扣完金币后，如果写背包/订单/发MQ 任一步失败，立刻调这个接口加回金币（amount>0=加）
     * 和 deductGold 对称，保证购买链路「扣金币 <-> 加背包」要么都成，要么全退
     * @return Map { ok:bool, new_balance:int, refunded_amount:int, code:int, reason:string }
     */
    @SuppressWarnings("unchecked")
    public Map<String, Object> refundGold(Long userId, Integer amount) {
        try {
            if (amount == null || amount <= 0) {
                // 传 0 或负数=无需退，直接返回成功，防止上层逻辑空退
                Map<String, Object> skip = new HashMap<>();
                skip.put("ok", true);
                skip.put("new_balance", getGold(userId));
                skip.put("refunded_amount", 0);
                return skip;
            }
            Map<String, Object> body = new HashMap<>();
            body.put("userId", userId);
            body.put("amount", amount);
            Map<String, Object> resp = restTemplate.postForObject(
                BASE + "/add",
                body,
                Map.class
            );
            return resp != null ? resp : defaultNetworkError(null, "refundGold null resp", userId, amount);
        } catch (Exception e) {
            return defaultNetworkError(e, "refundGold failed (CRITICAL 补偿失败！用户金币会亏)", userId, amount);
        }
    }

    /** 查金币余额，返回 int（默认 0）*/
    @SuppressWarnings("unchecked")
    public int getGold(Long userId) {
        try {
            Map<String, Object> resp = restTemplate.getForObject(
                BASE + "/" + userId,
                Map.class
            );
            if (resp == null || resp.get("gold") == null) return 0;
            return Integer.parseInt(resp.get("gold").toString());
        } catch (Exception e) {
            log.error("[AuthInternalClient] getGold failed, userId={}", userId, e);
            return 0;
        }
    }

    private Map<String, Object> defaultNetworkError(Exception e, String msg, Object... args) {
        log.error("[AuthInternalClient] {} args={}", msg, args, e);
        Map<String, Object> m = new HashMap<>();
        m.put("ok", false);
        m.put("code", 99);
        m.put("reason", "认证服务暂时离线，请稍后再试");
        return m;
    }
}
