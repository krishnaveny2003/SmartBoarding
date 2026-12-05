package com.example.smartboarding.room.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record RoomResponse(
		String id,
		String propertyId,
		String roomNumber,
		String type,
		int totalBeds,
		int occupiedBeds,
		int availableBeds,
		BigDecimal pricePerBed,
		boolean hasAttachedBath,
		String genderRestriction,
		List<String> facilities,
		String description,
		Integer floorNumber,
		String status,
		Instant createdAt,
		Instant updatedAt,
		List<BedAvailabilityResponse> beds,
		List<RoomImageResponse> images) {
}
