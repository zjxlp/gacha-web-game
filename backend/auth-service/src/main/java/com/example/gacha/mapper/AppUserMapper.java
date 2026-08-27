package com.example.gacha.mapper;

import com.example.gacha.domain.entity.AppUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import java.util.Optional;

@Mapper
public interface AppUserMapper {
    // @Select("SELECT id, username, password_hash as passwordHash, email, phone, avatar_url as avatarUrl, " +
    //         "status, last_login_time as lastLoginTime, last_login_ip as lastLoginIp, " +
    //         "created_time as createdTime, updated_time as updatedTime, deleted_time as deletedTime " +
    //         "FROM app_user WHERE username = #{username}")
    // Optional<AppUser> findByUsername(String username);

    @Select("SELECT id, username, password_hash as passwordHash, gold, gems " +
            "FROM app_user WHERE username = #{username}")
    Optional<AppUser> findByUsername(String username);

    @Insert("INSERT INTO app_user (username, password_hash, email, created_time, updated_time, status, last_login_time) " +
            "VALUES (#{username}, #{passwordHash}, #{email}, #{createdTime}, #{updatedTime}, #{status}, #{lastLoginTime})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int save(AppUser user);
    
    @Select("SELECT COUNT(*) FROM app_user WHERE deleted_time IS NULL")
    int countAll();
    
    @Select("SELECT COUNT(*) FROM app_user WHERE username = #{username} AND deleted_time IS NULL")
    int countByUsername(String username);
    
    default boolean existsByUsername(String username) {
        return countByUsername(username) > 0;
    }

    /** 购买链路：原子扣金币，where gold >= price 防止扣成负数，返回 affected_rows：0 = 金币不足 1 = 成功 */
    @Update("UPDATE app_user SET gold = gold - #{price} WHERE id = #{userId} AND gold >= #{price}")
    int deductGold(@Param("userId") Long userId, @Param("price") Integer price);

    /** 读金币余额（扣完返给前端顶栏刷新） */
    @Select("SELECT gold FROM app_user WHERE id = #{userId} LIMIT 1")
    Long getGoldById(@Param("userId") Long userId);

    /** 方案 A：前端每次刷新/路由切换，从后端查真余额（gold + gems），不被 JWT 签发那一刻的旧快照覆盖 */
    @Select("SELECT gold, gems FROM app_user WHERE id = #{userId} LIMIT 1")
    java.util.Map<String, Object> getAssetById(@Param("userId") Long userId);

    /** Saga 补偿：扣了金币但写背包/订单失败时，原路把金币加回去（SET gold = gold + amount，amount>0=加金币）
     *  注意：没有 WHERE gold >= ?（加回钱不用担心溢出负数，不加 where 更简单） */
    @Update("UPDATE app_user SET gold = gold + #{amount} WHERE id = #{userId}")
    int addGold(@Param("userId") Long userId, @Param("amount") Integer amount);
}
