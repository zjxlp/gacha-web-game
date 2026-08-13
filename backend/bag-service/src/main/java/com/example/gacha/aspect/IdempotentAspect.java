package com.example.gacha.aspect;

import java.time.Duration;
import java.util.Map;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import com.example.gacha.annotation.Idempotent;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.ResponseEntity;

import com.example.gacha.domain.dto.goldShop.BuyDTO;



@Component
@Aspect
public class IdempotentAspect {
    
    private final RedisTemplate<String, Object> redisTemplate;

    public IdempotentAspect(RedisTemplate<String, Object> redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @Around("@annotation(idempotent)")
    public Object around(
        ProceedingJoinPoint joinPoint, 
        Idempotent idempotent) throws Throwable {
            Object[] args = joinPoint.getArgs();
            String uuid = null;
            for (Object arg : args) {
             // BuyDTO 中有 getUUID() 方法
                if (arg instanceof BuyDTO buyDTO) {
                    uuid = buyDTO.getUuid();
                    break;
                }
            }

            if (uuid == null || uuid.isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of("success", false, "message", "请求参数缺失UUID"));
            }
            
            ServletRequestAttributes attributes = 
            (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            HttpServletRequest request = attributes.getRequest();
            String userId = (String) request.getAttribute("userId");

            String requestURI = request.getRequestURI();
            String idempotentKey = idempotent.key() + userId + ":" + requestURI + ":" + uuid;
            Boolean isFirst = redisTemplate.opsForValue().setIfAbsent(
                idempotentKey, "1", Duration.ofSeconds(idempotent.expireTime()));
            if (Boolean.FALSE.equals(isFirst)) {
                // 重复请求，直接返回
                return ResponseEntity.badRequest().body(Map.of("success", false, "message", idempotent.message()));
            }
        // 4. 正常执行原方法
        return joinPoint.proceed();
        }
}
