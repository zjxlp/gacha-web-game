package com.example.gacha.annotation;

import java.lang.annotation.*;

@Target(ElementType.METHOD)           // 用来限制自定义注解的使用方法，ElementType.METHOD注解只能用在方法上
@Retention(RetentionPolicy.RUNTIME)  // 注解存活的生命周期，运行时保留，才能被拦截器读取
@Documented
public @interface Idempotent {
    // 幂等 key 前缀，默认 "idempotent:"
    String key() default "idempotent:";

    /**
     * Redis过期时间，单位秒，默认60秒
     */
    long expireTime() default 60;

    /**
     * 重复请求抛出的提示文案
     */
    String message() default "请勿重复提交，请稍后重试";
}