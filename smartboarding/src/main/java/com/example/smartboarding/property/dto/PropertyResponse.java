package com.example.smartboarding.property.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import com.example.smartboarding.room.dto.RoomResponse;

public record PropertyResponse(
		String id,
		String ownerId,
		String ownerName,
		String ownerPhone,
		String name,
		String propertyType,
		String description,
		String address,
		String city,
		String nearestUniversity,
		String genderCategory,
		BigDecimal monthlyPrice,
		BigDecimal depositAmount,
		Double distanceKm,
		Double searchDistanceKm,
		String distanceDisplay,
		Double latitude,
		Double longitude,
		String status,
		String verificationStatus,
		List<String> amenities,
		List<RoomResponse> rooms,
		List<String> images,
		Instant createdAt,
		Instant updatedAt,
		Double rating,
		int reviewCount,
		BigDecimal minAvailablePricePerBed,
		BigDecimal maxAvailablePricePerBed,
		String moderationStatus,
		String moderationReason,
		String moderationReviewedBy,
		Instant moderationReviewedAt,
		String ownerEmail) {

	public PropertyResponse withSearchDistanceKm(Double value) {
		return new PropertyResponse(
				id, ownerId, ownerName, ownerPhone, name, propertyType, description, address, city,
				nearestUniversity, genderCategory, monthlyPrice, depositAmount, distanceKm, value,
				distanceDisplay, latitude, longitude, status, verificationStatus, amenities, rooms,
				images, createdAt, updatedAt, rating, reviewCount,
				minAvailablePricePerBed, maxAvailablePricePerBed, moderationStatus, moderationReason,
				moderationReviewedBy, moderationReviewedAt, ownerEmail);
	}
}
