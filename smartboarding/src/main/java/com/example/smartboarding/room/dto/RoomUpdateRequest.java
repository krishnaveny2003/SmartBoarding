package com.example.smartboarding.room.dto;

import java.math.BigDecimal;
import java.util.List;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

public record RoomUpdateRequest(
		@Size(max = 80) String roomNumber,
		@Size(max = 80) String type,
		@Min(1) Integer totalBeds,
		@DecimalMin("0.01") BigDecimal pricePerBed,
		Boolean hasAttachedBath,
		@Size(max = 40) String genderRestriction,
		@Size(max = 30) List<@Size(max = 60) String> facilities,
		@Size(max = 1000) String description,
		@Min(0) Integer floorNumber) {
	public boolean hasEditableFields() {
		return roomNumber != null || type != null || totalBeds != null || pricePerBed != null
				|| hasAttachedBath != null || genderRestriction != null || facilities != null
				|| description != null || floorNumber != null;
	}
}
