package com.example.gacha.mapper;

import com.example.gacha.domain.entity.AppUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Select;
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
}
