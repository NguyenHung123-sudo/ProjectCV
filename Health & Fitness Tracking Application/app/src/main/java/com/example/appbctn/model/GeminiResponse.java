package com.example.appbctn.model;

import java.util.List;

/**
 * Response model from Gemini REST API
 */
public class GeminiResponse {

    public List<Candidate> candidates;
    public PromptFeedback promptFeedback;

    public String getFirstText() {
        if (candidates != null && !candidates.isEmpty()) {
            Candidate c = candidates.get(0);
            if (c.content != null && c.content.parts != null && !c.content.parts.isEmpty()) {
                return c.content.parts.get(0).text;
            }
        }
        return null;
    }

    public static class Candidate {
        public Content content;
        public String finishReason;
    }

    public static class Content {
        public List<Part> parts;
        public String role;
    }

    public static class Part {
        public String text;
    }

    public static class PromptFeedback {
        public String blockReason;
    }
}
