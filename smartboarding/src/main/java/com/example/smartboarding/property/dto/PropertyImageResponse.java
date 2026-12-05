package com.example.smartboarding.property.dto;

import java.time.Instant;

public record PropertyImageResponse(
		String id,
		String propertyId,
		String originalFileName,
		String contentType,
		String url,
		Instant uploadedAt,
		boolean primary,
		int displayOrder) {
}
