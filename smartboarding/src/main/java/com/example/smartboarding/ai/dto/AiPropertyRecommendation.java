package com.example.smartboarding.ai.dto;

import java.math.BigDecimal;
import java.util.List;

public record AiPropertyRecommendation(
		String id,
		String name,
		String city,
		String nearestUniversity,
		String genderCategory,
		BigDecimal monthlyPrice,
		Double distanceKm,
		String distanceDisplay,
		List<String> amenities,
		List<String> images,
		Double rating,
		int reviewCount,
		List<AiRoomRecommendation> rooms) {
}
