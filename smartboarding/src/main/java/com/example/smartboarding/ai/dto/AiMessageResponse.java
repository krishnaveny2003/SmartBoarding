package com.example.smartboarding.ai.dto;

import java.time.Instant;

public record AiMessageResponse(String role, String content, Instant timestamp) {
}
