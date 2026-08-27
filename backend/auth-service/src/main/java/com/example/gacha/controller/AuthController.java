package com.example.gacha.controller;

import com.example.gacha.domain.dto.LoginRequest;
import com.example.gacha.domain.dto.LoginResponse;
import com.example.gacha.domain.dto.RegisterRequest;
import com.example.gacha.mapper.AppUserMapper;
import com.example.gacha.service.AuthService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private static final Logger log = LoggerFactory.getLogger(AuthController.class);
    private final AuthService authService;
    private final AppUserMapper appUserMapper;

    public AuthController(AuthService authService, AppUserMapper appUserMapper) {
        this.authService = authService;
        this.appUserMapper = appUserMapper;
    }

    @PostMapping("/register")
    public ResponseEntity<LoginResponse> register(@RequestBody RegisterRequest request) {
        LoginResponse response = authService.register(request);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@RequestBody LoginRequest request) {
        LoginResponse response = authService.login(request);
        return ResponseEntity.ok(response);
    }

    /**
     * 方案 A：前端每次刷新页面 / 路由切换 / 购买成功后，都调这个接口查真余额（gold+gems）
     * 身份来源：Gateway 已验签 JWT 并把 userId 塞到 X-User-Id 请求头里（内网可信，不需要再解 JWT）
     * 解决：JWT 签发时 gold/gems 是登录那一刻的快照，永远不变，前端不能只靠 parseJwt
     */
    @GetMapping("/user/asset")
    public ResponseEntity<Map<String, Object>> getUserAsset(
            @RequestHeader(value = "X-User-Id", required = false) String xUserIdHeader,
            @RequestParam(value = "userId", required = false) Long userIdQuery) {
        Long uid = null;
        try {
            if (xUserIdHeader != null && !xUserIdHeader.isBlank()) {
                uid = Long.parseLong(xUserIdHeader.trim());
            } else if (userIdQuery != null) {
                uid = userIdQuery;
            }
        } catch (NumberFormatException ignore) {
            uid = null;
        }

        Map<String, Object> resp = new HashMap<>();
        if (uid == null) {
            resp.put("ok", false);
            resp.put("message", "未登录");
            return ResponseEntity.status(401).body(resp);
        }

        Map<String, Object> asset = null;
        try {
            asset = appUserMapper.getAssetById(uid);
        } catch (Exception e) {
            log.error("getUserAsset uid={} 查数据库失败", uid, e);
        }
        if (asset == null) {
            resp.put("ok", false);
            resp.put("message", "用户不存在");
            resp.put("gold", 0);
            resp.put("gems", 0);
            return ResponseEntity.status(404).body(resp);
        }

        resp.put("ok", true);
        Number g = (Number) asset.getOrDefault("gold", 0);
        Number m = (Number) asset.getOrDefault("gems", 0);
        resp.put("gold", g.intValue());
        resp.put("gems", m.intValue());
        resp.put("userId", uid);
        return ResponseEntity.ok(resp);
    }
}
