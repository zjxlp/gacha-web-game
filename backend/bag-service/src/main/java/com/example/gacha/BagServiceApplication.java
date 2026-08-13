package com.example.gacha;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync  // 新增异步任务支持
@MapperScan("com.example.gacha.mapper")  // 扫描 Mapper 接口
public class BagServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(BagServiceApplication.class, args);
    }
}