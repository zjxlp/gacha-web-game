package com.example.gacha.domain.entity;

import java.time.LocalDateTime;

public class UserBag {
    
    private Long id;
    
    private Long userId;
    
    private Long itemId;
    
    private Integer quantity;
    
    private Integer isBound;
    
    private LocalDateTime obtainedTime;
    
    private String extraData;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public Long getItemId() { return itemId; }
    public void setItemId(Long itemId) { this.itemId = itemId; }
    public Integer getQuantity() { return quantity; }
    public void setQuantity(Integer quantity) { this.quantity = quantity; }
    public Integer getIsBound() { return isBound; }
    public void setIsBound(Integer isBound) { this.isBound = isBound; }
    public LocalDateTime getObtainedTime() { return obtainedTime; }
    public void setObtainedTime(LocalDateTime obtainedTime) { this.obtainedTime = obtainedTime; }
    public String getExtraData() { return extraData; }
    public void setExtraData(String extraData) { this.extraData = extraData; }
}
