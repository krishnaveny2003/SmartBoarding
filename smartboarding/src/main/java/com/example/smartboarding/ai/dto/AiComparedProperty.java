package com.example.smartboarding.ai.dto;

import java.math.BigDecimal;
import java.util.List;

public record AiComparedProperty(
		String requestedName,
		String id,
		String name,
		String propertyType,
		String description,
		String address,
		String city,
		String nearestUniversity,
		String genderCategory,
		String status,
		String verificationStatus,
		BigDecimal monthlyPrice,
		BigDecimal minAvailablePricePerBed,
		BigDecimal maxAvailablePricePerBed,
		List<String> amenities,
		Double rating,
		int reviewCount,
		List<AiRoomRecommendation> rooms) {
}
