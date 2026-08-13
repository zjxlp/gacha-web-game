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

    //插入用户背包
    @Insert("INSERT INTO user_bag (user_id, item_id, quantity, is_bound, obtained_time) " +
            "VALUES (#{userId}, #{itemId}, #{quantity}, #{isBound}, #{obtainedTime})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(UserBag userBag);

    //更新用户背包数量
    @Update("UPDATE user_bag SET quantity = #{quantity} WHERE user_id = #{userId} AND item_id = #{itemId}")
    int updateQuantity(Long userId, Long itemId, Integer quantity);

    //删除用户背包
    @Delete("DELETE FROM user_bag WHERE id = #{id}")
    int delete(Long id);
}