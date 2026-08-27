package com.example.gacha.client;

import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestTemplate;

/**
 * 服务间 HTTP 调用：通过服务名（auth-service）走 Nacos + Spring Cloud LoadBalancer
 * 这样不用写死容器内部 IP，Gateway 的 IP 缓存坑在这不会有（每次请求 LoadBalancer 实时 DNS 解析）
 */
@Configuration
public class RestClientConfig {

    @Bean
    @LoadBalanced
    public RestTemplate restTemplate() {
        return new RestTemplate();
    }
}
