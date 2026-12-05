package com.example.smartboarding.review.dto;

import java.time.Instant;

public record ReviewResponse(
		String id,
		String propertyId,
		String studentName,
		String studentAvatar,
		int rating,
		String title,
		String comment,
		boolean verifiedStay,
		boolean ownedByCurrentStudent,
		Instant createdAt,
		Instant updatedAt) {
}
