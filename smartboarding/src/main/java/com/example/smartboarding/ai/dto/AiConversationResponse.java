package com.example.smartboarding.ai.dto;

import java.time.Instant;
import java.util.List;

public record AiConversationResponse(
		String id,
		String title,
		List<AiMessageResponse> messages,
		Instant createdAt,
		Instant updatedAt) {
}
