package com.example.gacha.service;

import com.example.gacha.domain.dto.CharacterDTO;
import com.example.gacha.domain.entity.CharacterDef;
import com.example.gacha.domain.entity.UserCharacter;
import com.example.gacha.mapper.UserCharacterMapper;
import com.example.gacha.mapper.CharacterDefMapper;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.stereotype.Service;
import java.util.ArrayList;
import java.util.List;

@Service
@Transactional
public class CharacterService {

    private final UserCharacterMapper userCharacterMapper;
    private final CharacterDefMapper characterDefMapper;

    public CharacterService(UserCharacterMapper userCharacterMapper, CharacterDefMapper characterDefMapper) {
        this.userCharacterMapper = userCharacterMapper;
        this.characterDefMapper = characterDefMapper;
    }

    @Transactional(readOnly = true)
    public List<CharacterDTO> getUserCharacters(Long userId) {
        List<UserCharacter> userCharacters = userCharacterMapper.findByUserId(userId);
        List<CharacterDTO> result = new ArrayList<>();

        for (UserCharacter uc : userCharacters) {
            CharacterDTO dto = new CharacterDTO();
            CharacterDef def = characterDefMapper.findById(uc.getCharacterId());
            
            dto.setUserId(uc.getUserId());
            dto.setCharacterId(uc.getCharacterId());
            dto.setLevel(uc.getLevel());
            dto.setExperience(uc.getExperience());
            dto.setEvolutionLevel(uc.getEvolutionLevel());
            dto.setFriendship(uc.getFriendship());
            // dto.setPower(uc.getPower());
            
            if (def != null) {
                dto.setName(def.getName());
                dto.setRarity(def.getRarity());
                dto.setElement(def.getElement());
                dto.setAttack(def.getAttack());
                dto.setDefense(def.getDefense());
                dto.setHp(def.getHp());
                dto.setSkillDesc(def.getSkillDesc());
                dto.setExtraData(def.getExtraData());
                dto.setIconUrl(def.getIconUrl());
                dto.setCharacter1Url(def.getCharacter1Url());
            }
            
            result.add(dto);
        }
        
        return result;
    }

    public UserCharacter addCharacter(Long userId, Long characterId) {
        UserCharacter existing = userCharacterMapper.findByUserIdAndCharacterId(userId, characterId);
        if (existing != null) {
            return existing;
        }

        UserCharacter userCharacter = new UserCharacter();
        userCharacter.setUserId(userId);
        userCharacter.setCharacterId(characterId);
        userCharacter.setLevel(1);
        userCharacter.setExperience(0);
        userCharacter.setEvolutionLevel(0);
        userCharacter.setFriendship(0);
        userCharacter.setPower(0);
        
        userCharacterMapper.insert(userCharacter);
        return userCharacter;
    }

    public UserCharacter updateCharacter(UserCharacter userCharacter) {
        userCharacterMapper.update(userCharacter);
        return userCharacter;
    }

    public void deleteCharacter(Long id) {
        userCharacterMapper.delete(id);
    }
}