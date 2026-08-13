package com.example.gacha.service;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

@Service
public class AiService {
    
    private final ChatClient chatClient;
    
    public AiService(ChatClient.Builder chatClientBuilder) {
        this.chatClient = chatClientBuilder.build();
    }
    
    public String chat(String message) {
        return chatClient.prompt().user(message).call().content();
    }
    
    public String generateStory(String characterName) {
        String prompt = String.format("请为游戏角色'%s'创作一个简短的背景故事，不超过200字。", characterName);
        return chatClient.prompt().user(prompt).call().content();
    }
}