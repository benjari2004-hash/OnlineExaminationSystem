package com.exam.service;

import java.util.List;

public interface AIService {
    boolean isConfigured();
    String chat(String userMessage, List<ChatMessage> history) throws Exception;
}
