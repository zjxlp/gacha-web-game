package com.example.gacha;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.http.server.reactive.ServerHttpRequest;

@SpringBootApplication
@EnableDiscoveryClient
public class GatewayApplication {

    @Bean
    public GlobalFilter loggingFilter() {
    return (exchange, chain) -> {
        ServerHttpRequest request = exchange.getRequest();
        System.out.println("=== Gateway 转发 ===");
        System.out.println("URL: " + request.getURI());
        System.out.println("Headers: " + request.getHeaders());
        System.out.println("====================");
        return chain.filter(exchange);
    };
}
    public static void main(String[] args) {
        SpringApplication.run(GatewayApplication.class, args);
    }

}


