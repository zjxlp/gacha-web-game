package com.example.gacha.service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.ZoneId;
import org.springframework.stereotype.Service;

@Service
public class TimeService {

    private static final DateTimeFormatter ISO_FORMATTER = 
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /**
     * 获取当前服务器时间戳（毫秒）
     */
    public long getCurrentTimestamp() {
        return System.currentTimeMillis();
    }

    /**
     * 获取当前服务器时间（LocalDateTime）
     */
    public LocalDateTime getCurrentDateTime() {
        return LocalDateTime.now();
    }

    /**
     * 获取当前时间的格式化字符串（yyyy-MM-dd HH:mm:ss）
     */
    public String getCurrentDateTimeStr() {
        return LocalDateTime.now().format(ISO_FORMATTER);
    }

    /**
     * 判断当前时间是否在 [start, end] 区间内（包含边界）
     * @param start 开始时间（格式 yyyy-MM-dd HH:mm:ss）
     * @param end 结束时间（格式 yyyy-MM-dd HH:mm:ss）
     */
    public boolean isNowBetween(String start, String end) {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime startTime = LocalDateTime.parse(start, ISO_FORMATTER);
        LocalDateTime endTime = LocalDateTime.parse(end, ISO_FORMATTER);
        return (now.isEqual(startTime) || now.isAfter(startTime)) &&
               (now.isEqual(endTime) || now.isBefore(endTime));
    }

    /**
     * 判断当前时间是否在 [start, end] 区间内（包含边界）
     * @param start 开始时间（LocalDateTime）
     * @param end 结束时间（LocalDateTime）
     */
    public boolean isNowBetween(LocalDateTime start, LocalDateTime end) {
        LocalDateTime now = LocalDateTime.now();
        return (now.isEqual(start) || now.isAfter(start)) &&
               (now.isEqual(end) || now.isBefore(end));
    }

    /**
     * 获取当前时间距指定时间点的剩余毫秒数（用于倒计时）
     */
    public long getRemainingMillis(LocalDateTime targetTime) {
        LocalDateTime now = LocalDateTime.now();
        if (now.isAfter(targetTime)) {
            return 0L;
        }
        return java.time.Duration.between(now, targetTime).toMillis();
    }

    /**
     * 获取当天剩余秒数（常用于设置 Redis 过期时间为当天午夜）
     */
    public long getSecondsUntilMidnight() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime midnight = now.toLocalDate().plusDays(1).atStartOfDay();
        return java.time.Duration.between(now, midnight).getSeconds();
    }
}