package com.example.smartboarding.room.dto;

public record BedAvailabilityResponse(
		String id,
		int number,
		String status,
		boolean available) {
}
