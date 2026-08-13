package com.example.gacha.domain.event;

import java.io.Serializable;

public class BagChangeEvent implements Serializable {
    
    private static final long serialVersionUID = 1L;
    
    private Long userId;
    private Long itemId;
    private int quantity;
    private String changeType; // ADD, REMOVE, USE
    
    public BagChangeEvent() {
    }
    
    public BagChangeEvent(Long userId, Long itemId, int quantity, String changeType) {
        this.userId = userId;
        this.itemId = itemId;
        this.quantity = quantity;
        this.changeType = changeType;
    }
    
    public Long getUserId() {
        return userId;
    }
    
    public void setUserId(Long userId) {
        this.userId = userId;
    }
    
    public Long getItemId() {
        return itemId;
    }
    
    public void setItemId(Long itemId) {
        this.itemId = itemId;
    }
    
    public int getQuantity() {
        return quantity;
    }
    
    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }
    
    public String getChangeType() {
        return changeType;
    }
    
    public void setChangeType(String changeType) {
        this.changeType = changeType;
    }
}