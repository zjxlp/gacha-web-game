package com.example.gacha.interceptor;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;

@Component
public class GoldShopInter implements HandlerInterceptor {

    // 和 auth-service 的 app.jwt.secret 保持一致
    @Value("${app.jwt.secret}")
    private String secretKey;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        
        System.out.println("=== 收到请求 ===");
        java.util.Enumeration<String> headerNames = request.getHeaderNames();
        while (headerNames.hasMoreElements()) {
            String name = headerNames.nextElement();
            System.out.println(name + ": " + request.getHeader(name));
        }
        System.out.println("================");
        
        // 1. 从 Header 获取 token
        String authHeader = request.getHeader("Authorization");
        
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            response.setStatus(401);
            response.setContentType("text/plain;charset=UTF-8");
            response.getWriter().write("未登录");
            return false;
        }
        
        // 2. 提取 token（去掉 "Bearer " 前缀）
        String token = authHeader.substring(7);
        
        try {
            // 3. 解析 token
            SecretKey key = Keys.hmacShaKeyFor(secretKey.getBytes(StandardCharsets.UTF_8));
            Claims claims = Jwts.parser()
                    .verifyWith(key)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            
            // 4. 提取 userId，存入 request 供 Controller 使用
            String userId = claims.get("userId").toString();
            request.setAttribute("userId", userId);
            
            return true;  // 放行
        } catch (Exception e) {
            System.out.println("=== Token 解析失败 ===");
            System.out.println("错误类型: " + e.getClass().getName());
            System.out.println("错误信息: " + e.getMessage());
            e.printStackTrace();
            System.out.println("====================");
    
        response.setStatus(401);
        response.setContentType("text/plain;charset=UTF-8"); 
        response.getWriter().write("token无效或已过期: " + e.getMessage());
        return false;
        }
    }
}