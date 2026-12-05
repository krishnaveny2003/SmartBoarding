package com.example.smartboarding.room.dto;

import java.math.BigDecimal;
import java.util.List;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record RoomCreateRequest(
		@NotBlank @Size(max = 80) String roomNumber,
		@NotBlank @Size(max = 80) String type,
		@NotNull @Min(1) Integer totalBeds,
		@NotNull @DecimalMin("0.01") BigDecimal pricePerBed,
		boolean hasAttachedBath,
		@Size(max = 40) String genderRestriction,
		@Size(max = 30) List<@NotBlank @Size(max = 60) String> facilities,
		@Size(max = 1000) String description,
		@Min(0) Integer floorNumber) {
}
