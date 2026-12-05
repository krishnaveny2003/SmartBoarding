package com.example.smartboarding.ai.dto;

import java.math.BigDecimal;
import java.util.List;

public record AiRoomRecommendation(
		String roomNumber,
		String type,
		BigDecimal pricePerBed,
		int totalBeds,
		int occupiedBeds,
		int availableBeds,
		List<String> facilities,
		List<AiBedAvailability> beds,
		List<AiRoomImage> images) {
}
