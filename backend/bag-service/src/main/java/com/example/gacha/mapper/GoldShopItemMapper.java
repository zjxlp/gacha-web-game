package com.example.gacha.mapper;

import com.example.gacha.domain.entity.GoldShopItem;
import com.example.gacha.domain.entity.goldShop.GoldShopOrderEntity;



import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import java.util.List;
import org.apache.ibatis.annotations.Insert;

@Mapper
public interface GoldShopItemMapper {
    @Select("select * from gold_shop_items")
    List<GoldShopItem> findAll();
    
    @Update("update gold_shop_items set quantity = quantity - 1 where id = #{itemId}")
    int decreaseStock(Long itemId);
    
    @Select("select quantity from gold_shop_items where id = #{itemId}")
    Integer getStock(Long itemId);

    @Insert("insert into gold_shop_order (id, user_id, item_id, price, status) values (#{id}, #{userId}, #{itemId}, #{price},'INIT')")
    int insert(GoldShopOrderEntity goldShopOrder);


}
