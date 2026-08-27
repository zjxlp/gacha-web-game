package com.example.gacha.mapper;

import com.example.gacha.domain.entity.GoldShopItem;
import com.example.gacha.domain.entity.goldShop.GoldShopOrderEntity;



import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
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

    /* ========== 购买链路：扣金币 + 进背包 新增 4 条跨库 SQL（同一 MySQL 实例，跨 schema 直接写库名前缀） ========== */

    /** 查秒杀商品的真实 seckill_price + 对应 itemId（不信任前端传的 price，防止抓包改价格白嫖） */
    @Select("SELECT id, item_id, seckill_price, is_bound, quantity FROM gold_shop_items WHERE id = #{itemId} LIMIT 1")
    GoldShopItem findShopItemById(Long itemId);

    /** 订单状态：扣金币+进背包成功后把 INIT → PAID；失败 → FAILED（方便对账） */
    @Update("UPDATE gold_shop_order SET status = #{status} WHERE id = #{orderId}")
    int updateOrderStatus(@Param("orderId") Long orderId, @Param("status") String status);

}
