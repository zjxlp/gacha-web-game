package com.example.gacha.mapper;

import com.example.gacha.domain.entity.UserBag;
import org.apache.ibatis.annotations.*;
import java.util.List;

@Mapper
public interface UserBagMapper {
    //根据用户id查询用户背包
    @Select("SELECT * FROM user_bag WHERE user_id = #{userId}")
    List<UserBag> findByUserId(Long userId);

    //根据用户id查询用户背包详情
    @Select("SELECT * FROM user_bag WHERE user_id = #{userId} AND item_id = #{itemId}")
    UserBag findByUserIdAndItemId(Long userId, Long itemId);

    //插入用户背包（双保险：显式传 id 列 + 代码里 setId 雪花 ID，不管数据库有没有开 AUTO_INCREMENT 都不报错）
    // → 彻底杜绝 Navicat 勾选了自增但实际没生效时的 "Field 'id' doesn't have a default value"
    @Insert("INSERT INTO user_bag (id, user_id, item_id, quantity, is_bound, obtained_time) " +
            "VALUES (#{id}, #{userId}, #{itemId}, #{quantity}, #{isBound}, #{obtainedTime})")
    int insert(UserBag userBag);

    //更新用户背包数量（读-改-写，适合修改为具体指定数量场景）
    @Update("UPDATE user_bag SET quantity = #{quantity} WHERE user_id = #{userId} AND item_id = #{itemId}")
    int updateQuantity(Long userId, Long itemId, Integer quantity);

    //【原子加数量】同一个物品已经存在就直接数据库里 quantity = quantity + delta（加/减都行，delta=负数=扣）
    // → 解决并发 2 次购买同时买：读 existing.getQuantity 再 +1 写回 会丢更新（2 次都从 9 读到变 10）
    @Update("UPDATE user_bag SET quantity = quantity + #{delta} WHERE user_id = #{userId} AND item_id = #{itemId}")
    int addQuantity(@Param("userId") Long userId, @Param("itemId") Long itemId, @Param("delta") Integer delta);

    //删除用户背包
    @Delete("DELETE FROM user_bag WHERE id = #{id}")
    int delete(Long id);
}