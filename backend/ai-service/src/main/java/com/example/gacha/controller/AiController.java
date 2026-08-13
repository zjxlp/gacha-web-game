package com.example.gacha.controller;

import com.example.gacha.service.AiService;

import java.io.IOException;
import java.io.InputStream;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/ai")
public class AiController {
    
    private final AiService aiService;
    
    public AiController(AiService aiService) {
        this.aiService = aiService;
    }
    
    // @PostMapping(value = "/chat", consumes = "text/plain")
    // public String chat(@RequestBody InputStream body) throws IOException {
    //     return aiService.chat(new String(body.readAllBytes()));
    // }
    
    @PostMapping("/chat")
    public String chat(@RequestBody String body) {
        return aiService.chat(body);
    }
    
    @GetMapping("/story/{characterName}")
    public String generateStory(@PathVariable String characterName) {
        return aiService.generateStory(characterName);
    }
}