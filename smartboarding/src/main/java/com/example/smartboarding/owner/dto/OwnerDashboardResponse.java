package com.example.smartboarding.owner.dto;

import java.util.List;

import com.example.smartboarding.property.dto.PropertyResponse;

public record OwnerDashboardResponse(
		long totalProperties,
		long activeProperties,
		long inactiveProperties,
		Long pendingPropertyVerification,
		boolean propertyVerificationTracked,
		long totalRooms,
		long totalBeds,
		long occupiedBeds,
		long availableBeds,
		String ownerVerificationStatus,
		List<PropertyActivityResponse> recentPropertyActivities,
		PropertyResponse registrationProperty,
		List<PropertyResponse> properties) {
}
