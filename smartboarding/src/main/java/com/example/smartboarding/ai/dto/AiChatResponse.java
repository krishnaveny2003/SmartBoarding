package com.example.smartboarding.ai.dto;

import java.util.List;

public record AiChatResponse(
		String conversationId,
		String message,
		String replyText,
		List<AiPropertyRecommendation> recommendedProperties,
		List<String> criteria,
		AiPropertyComparison comparison) {
}
