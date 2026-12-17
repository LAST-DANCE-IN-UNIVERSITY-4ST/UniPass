package vn.unipass.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Google Gemini multimodal OCR for CCCD. Get a key at https://aistudio.google.com/apikey
 * Docs: https://ai.google.dev/gemini-api/docs/image-understanding
 *
 * @param apiKey API key
 * @param model primary model id
 * @param fallbackModels comma-separated fallbacks tried on 429/503
 * @param timeoutMs HTTP timeout
 * @param maxRetries retries per model on transient errors
 */
@ConfigurationProperties(prefix = "unipass.gemini-ocr")
public record GeminiOcrProperties(
        String apiKey, String model, String fallbackModels, long timeoutMs, int maxRetries) {}
