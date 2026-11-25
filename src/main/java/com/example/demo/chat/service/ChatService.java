package com.example.demo.chat.service;

import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;

import org.springframework.ai.ollama.OllamaChatModel;

@Service
@RequiredArgsConstructor
public class ChatService {
    private final OllamaChatModel chatModel;

    public String getAiResult(String question){
        return chatModel.call(question);
    }
}

