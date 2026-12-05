package com.example.smartboarding.owner.dto;

import java.time.Instant;

public record PropertyActivityResponse(
		String propertyId,
		String propertyName,
		String activityType,
		String propertyStatus,
		Instant occurredAt) {
}
