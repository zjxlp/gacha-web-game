package com.example.gacha.mapper;

import com.example.gacha.domain.entity.CharacterDef;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import java.util.List;

@Mapper
public interface CharacterDefMapper {
    @Select("SELECT * FROM character_def WHERE character_id = #{characterId}")
    CharacterDef findById(Long characterId);

    @Select("SELECT * FROM character_def")
    List<CharacterDef> findAll();
}