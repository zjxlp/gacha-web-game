package com.example.gacha.mapper;

import com.example.gacha.domain.entity.UserCharacter;
import org.apache.ibatis.annotations.*;
import java.util.List;

@Mapper
public interface UserCharacterMapper {
    @Select("SELECT id, user_id as userId, character_id as characterId, level, experience, " +
            "evolution_level as evolutionLevel, friendship, power, obtained_time as obtainedTime, " +
            "updated_time as updatedTime FROM character_user WHERE user_id = #{userId}")
    List<UserCharacter> findByUserId(Long userId);

    @Select("SELECT id, user_id as userId, character_id as characterId, level, experience, " +
            "evolution_level as evolutionLevel, friendship, power, obtained_time as obtainedTime, " +
            "updated_time as updatedTime FROM character_user WHERE user_id = #{userId} AND character_id = #{characterId}")
    UserCharacter findByUserIdAndCharacterId(Long userId, Long characterId);

    @Insert("INSERT INTO character_user (user_id, character_id, level, experience, evolution_level, " +
            "friendship, power, obtained_time) VALUES (#{userId}, #{characterId}, #{level}, " +
            "#{experience}, #{evolutionLevel}, #{friendship}, #{power}, #{obtainedTime})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(UserCharacter userCharacter);

    @Update("UPDATE character_user SET level = #{level}, experience = #{experience}, " +
            "evolution_level = #{evolutionLevel}, friendship = #{friendship}, power = #{power} " +
            "WHERE id = #{id}")
    int update(UserCharacter userCharacter);

    @Delete("DELETE FROM character_user WHERE id = #{id}")
    int delete(Long id);
}