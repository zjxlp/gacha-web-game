package com.example.gacha.domain.dto;

import lombok.Data;

@Data
public class LoginResponse {
    private String status;//登录状态`
    private String token;
    private String type = "Bearer";
    private Long userId;
    private String username;

    public LoginResponse(String status) {
        this.status = status;
    }
    public LoginResponse(String token, Long userId, String status) {
        this.token = token;
        this.userId = userId;
        this.status = status;
    }
}
