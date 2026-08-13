package com.example.gacha.mapper;

import com.example.gacha.domain.entity.ItemDef;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;


@Mapper
public interface ItemDefMapper {
    
    @Select("SELECT * FROM item_def WHERE id = #{id}")
    ItemDef findById(Long id);
}