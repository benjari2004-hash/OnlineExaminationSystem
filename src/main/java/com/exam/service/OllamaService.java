package com.exam.service;

import java.util.List;

/**
 * AIService implementation for a local Ollama instance.
 *
 * Ollama exposes an OpenAI-compatible REST endpoint at /v1/chat/completions,
 * so this class delegates to OpenAIService with the Ollama base URL.
 * No API key is required — Ollama accepts any Bearer token and ignores it.
 */
public class OllamaService implements AIService {

    private final String        ollamaBaseUrl;
    private final OpenAIService delegate;

    public OllamaService(String model, String ollamaBaseUrl) {
        this.ollamaBaseUrl = ollamaBaseUrl;
        // Pass "ollama" as the token so OpenAIService's isConfigured() returns true.
        // Ollama ignores the Authorization header entirely.
        this.delegate = new OpenAIService("ollama", model, ollamaBaseUrl + "/v1");
    }

    @Override
    public boolean isConfigured() {
        return true; // Local Ollama requires no API key.
    }

    @Override
    public String chat(String userMessage, List<ChatMessage> history) throws Exception {
        try {
            return delegate.chat(userMessage, history);
        } catch (Exception e) {
            String msg = e.getMessage() != null ? e.getMessage() : "";
            // Wrap low-level connection errors with a user-friendly Ollama-specific message.
            if (msg.contains("Cannot connect") || msg.contains("Connection refused")
                    || msg.contains("ConnectException")) {
                throw new Exception(
                    "Ollama is not running at " + ollamaBaseUrl + ".\n\n"
                    + "Start Ollama with:  ollama serve\n"
                    + "Then send your message again.");
            }
            throw e;
        }
    }
}
