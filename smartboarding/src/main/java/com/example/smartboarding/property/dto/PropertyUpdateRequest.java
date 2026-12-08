package com.example.smartboarding.property.dto;

import java.math.BigDecimal;
import java.util.List;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import com.example.smartboarding.property.PropertyArea;

public record PropertyUpdateRequest(
		@Size(max = 160) String name,
		@Size(max = 40) String propertyType,
		@Size(max = 5000) String description,
		@Size(max = 500) String address,
		@Size(max = 120) String city,
		@Size(max = 160) String nearestUniversity,
		@Size(max = 40) String genderCategory,
		@DecimalMin("0.01") BigDecimal monthlyPrice,
		@DecimalMin("0.0") BigDecimal depositAmount,
		@DecimalMin("0.0") Double distanceKm,
		@Size(max = 120) String distanceDisplay,
		@DecimalMin("-90.0") @DecimalMax("90.0") Double latitude,
		@DecimalMin("-180.0") @DecimalMax("180.0") Double longitude,
		@Pattern(regexp = "(?i)^(ACTIVE|HIDDEN|INACTIVE)$",
				message = "Status must be Active or Hidden.")
		String status,
		@Size(max = 12) List<@NotBlank @Size(max = 120) String> amenities,
		List<Object> rooms,
		List<String> images,
		@jakarta.validation.constraints.Pattern(regexp = PropertyArea.VALIDATION_PATTERN) String area) {
	public PropertyUpdateRequest(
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
			String distanceDisplay,
			Double latitude,
			Double longitude,
			String status,
			List<String> amenities,
			List<Object> rooms,
			List<String> images) {
		this(name, propertyType, description, address, city, nearestUniversity, genderCategory,
				monthlyPrice, depositAmount, distanceKm, distanceDisplay, latitude, longitude,
				status, amenities, rooms, images, null);
	}

	public boolean hasEditableFields() {
		return name != null || propertyType != null || description != null || address != null || city != null
				|| nearestUniversity != null || genderCategory != null || monthlyPrice != null
				|| depositAmount != null || distanceKm != null || distanceDisplay != null
				|| latitude != null || longitude != null || status != null || amenities != null || area != null;
	}

	public boolean hasPropertyDetails() {
		return name != null || propertyType != null || description != null || address != null || city != null
				|| nearestUniversity != null || genderCategory != null || monthlyPrice != null
				|| depositAmount != null || distanceKm != null || distanceDisplay != null
				|| latitude != null || longitude != null || area != null;
	}

	public boolean hasUnsupportedFeatures() {
		return hasEntries(rooms);
	}

	public boolean hasInlineImages() {
		return hasEntries(images);
	}

	private static boolean hasEntries(List<?> values) {
		return values != null && !values.isEmpty();
	}
}
