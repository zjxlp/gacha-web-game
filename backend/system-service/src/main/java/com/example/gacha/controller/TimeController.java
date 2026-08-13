package com.example.gacha.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.gacha.service.TimeService;



@RestController
@RequestMapping("/api/system")
public class TimeController {
    
    private final TimeService timeService;

    public TimeController(TimeService timeService) {
        this.timeService = timeService;
    }

    @GetMapping("/time") 
    public Long getTime() {
        return timeService.getCurrentTimestamp();
    }

    // @GetMapping("/status")
    // public String getStatus() {
    //     return "OK";
    // }
}
