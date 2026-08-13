package com.example.gacha.domain.entity;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class AppUser {
    
    private Long id;
    
    private String username;
    
    private String passwordHash;
    
    private String email;
    
    private String phone;
    
    private String avatarUrl;
    
    private Long gold = 0L;
    
    private Long gems = 0L;
    
    private Integer status = 1;
    
    private LocalDateTime createdTime;
    
    private LocalDateTime updatedTime;
    
    private LocalDateTime lastLoginTime;
    
    private String lastLoginIp;
    
    private LocalDateTime deletedTime;

    // public AppUser() {
    // }

    // public Long getId() {
    //     return id;
    // }

    // public void setId(Long id) {
    //     this.id = id;
    // }

    // public String getUsername() {
    //     return username;
    // }

    // public void setUsername(String username) {
    //     this.username = username;
    // }

    // public String getPasswordHash() {
    //     return passwordHash;
    // }

    // public void setPasswordHash(String passwordHash) {
    //     this.passwordHash = passwordHash;
    // }

    // public String getEmail() {
    //     return email;
    // }

    // public void setEmail(String email) {
    //     this.email = email;
    // }

    // public String getPhone() {
    //     return phone;
    // }

    // public void setPhone(String phone) {
    //     this.phone = phone;
    // }

    // public String getAvatarUrl() {
    //     return avatarUrl;
    // }

    // public void setAvatarUrl(String avatarUrl) {
    //     this.avatarUrl = avatarUrl;
    // }

    // public Integer getStatus() {
    //     return status;
    // }

    // public void setStatus(Integer status) {
    //     this.status = status;
    // }

    // public LocalDateTime getCreatedTime() {
    //     return createdTime;
    // }

    // public void setCreatedTime(LocalDateTime createdTime) {
    //     this.createdTime = createdTime;
    // }

    // public LocalDateTime getUpdatedTime() {
    //     return updatedTime;
    // }

    // public void setUpdatedTime(LocalDateTime updatedTime) {
    //     this.updatedTime = updatedTime;
    // }

    // public LocalDateTime getLastLoginTime() {
    //     return lastLoginTime;
    // }

    // public void setLastLoginTime(LocalDateTime lastLoginTime) {
    //     this.lastLoginTime = lastLoginTime;
    // }

    // public String getLastLoginIp() {
    //     return lastLoginIp;
    // }

    // public void setLastLoginIp(String lastLoginIp) {
    //     this.lastLoginIp = lastLoginIp;
    // }

    // public LocalDateTime getDeletedTime() {
    //     return deletedTime;
    // }

    // public void setDeletedTime(LocalDateTime deletedTime) {
    //     this.deletedTime = deletedTime;
    // }
}