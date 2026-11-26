package com.example.demo.chat.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.demo.chat.service.ChatService;

import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;

@RestController
@RequiredArgsConstructor
@Log4j2
public class ChatController {
    private final ChatService chatService;

    @GetMapping("/api/chat")
    public ResponseEntity<String> getAiResult(@RequestParam(required = true) String question) {
    	System.out.println("question:::" + question);
    	log.info("question ::: {}",question);
    	String result = chatService.getAiResult(question);
    	log.info("result ::: {}",result);
        return ResponseEntity.ok(result);
    }
}
