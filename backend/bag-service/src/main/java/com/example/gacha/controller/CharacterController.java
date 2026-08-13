package com.example.gacha.controller;

import com.example.gacha.domain.dto.CharacterDTO;
import com.example.gacha.domain.entity.UserCharacter;
import com.example.gacha.service.CharacterService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/bag/character")
public class CharacterController {

    private final CharacterService characterService;

    public CharacterController(CharacterService characterService) {
        this.characterService = characterService;
    }

    @GetMapping("/{userId}")
    public ResponseEntity<List<CharacterDTO>> getUserCharacters(@PathVariable Long userId) {
        return ResponseEntity.ok(characterService.getUserCharacters(userId));
    }

    @PostMapping("/add")
    public ResponseEntity<UserCharacter> addCharacter(@RequestBody Map<String, Object> request) {
        Long userId = ((Number) request.get("userId")).longValue();
        Long characterId = ((Number) request.get("characterId")).longValue();
        return ResponseEntity.ok(characterService.addCharacter(userId, characterId));
    }

    @PostMapping("/update")
    public ResponseEntity<UserCharacter> updateCharacter(@RequestBody UserCharacter userCharacter) {
        return ResponseEntity.ok(characterService.updateCharacter(userCharacter));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteCharacter(@PathVariable Long id) {
        characterService.deleteCharacter(id);
        return ResponseEntity.ok().build();
    }
}