package com.example.gacha.controller;

import com.example.gacha.domain.dto.BagItemDTO;
import com.example.gacha.service.BagService;
import org.springframework.http.ResponseEntity;

import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/bag/backpack")
public class BagController {

    private final BagService bagService;

    public BagController(BagService bagService) {
        this.bagService = bagService;
    }

    @GetMapping("/{userId}")
    public ResponseEntity<List<BagItemDTO>> getUserBag(@PathVariable Long userId) {
        return ResponseEntity.ok(bagService.getUserBag(userId));
    }
}
