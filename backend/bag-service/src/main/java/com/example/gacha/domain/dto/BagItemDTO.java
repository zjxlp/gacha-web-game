package com.example.gacha.domain.dto;

import java.io.Serializable;
import lombok.Data;
import lombok.Builder;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;



@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BagItemDTO implements Serializable {

    // 序列化版本号，MQ需要序列化，所以需要指定版本号
    private static final long serialVersionUID = 1L;

    private Long id;
    private Long userId;
    private Long itemId;
    private Integer quantity;
    private Integer isBound;
    private String obtainedTime;
    private String name;
    private String iconUrl;
    private Integer rarity;
    private Integer itemType;
    private String description;
    private String extraData;
    
    // public Long getId() { return id; }
    // public void setId(Long id) { this.id = id; }
    // public Long getUserId() { return userId; }
    // public void setUserId(Long userId) { this.userId = userId; }
    // public Long getItemId() { return itemId; }
    // public void setItemId(Long itemId) { this.itemId = itemId; }
    // public Integer getQuantity() { return quantity; }
    // public void setQuantity(Integer quantity) { this.quantity = quantity; }
    // public Integer getIsBound() { return isBound; }
    // public void setIsBound(Integer isBound) { this.isBound = isBound; }
    // public String getObtainedTime() { return obtainedTime; }
    // public void setObtainedTime(String obtainedTime) { this.obtainedTime = obtainedTime; }
    // public String getName() { return name; }
    // public void setName(String name) { this.name = name; }
    // public String getIconUrl() { return iconUrl; }
    // public void setIconUrl(String iconUrl) { this.iconUrl = iconUrl; }
    // public Integer getRarity() { return rarity; }
    // public void setRarity(Integer rarity) { this.rarity = rarity; }
    // public Integer getItemType() { return itemType; }
    // public void setItemType(Integer itemType) { this.itemType = itemType; }
    // public String getDescription() { return description; }
    // public void setDescription(String description) { this.description = description; }
    // public String getExtraData() { return extraData; }
    // public void setExtraData(String extraData) { this.extraData = extraData; }
}
