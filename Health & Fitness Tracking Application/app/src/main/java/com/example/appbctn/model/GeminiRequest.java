package com.example.appbctn.model;

import java.util.List;

/**
 * Request model for Gemini REST API
 */
public class GeminiRequest {

    public List<Content> contents;
    public GenerationConfig generationConfig;

    public GeminiRequest(List<Content> contents) {
        this.contents = contents;
        this.generationConfig = new GenerationConfig();
    }

    public static class Content {
        public String role;         // "user" or "model"
        public List<Part> parts;

        public Content(String role, String text) {
            this.role = role;
            this.parts = List.of(new Part(text));
        }
    }

    public static class Part {
        public String text;

        public Part(String text) {
            this.text = text;
        }
    }

    public static class GenerationConfig {
        public float temperature = 0.8f;
        public int maxOutputTokens = 1024;
        public float topP = 0.95f;
    }
}
