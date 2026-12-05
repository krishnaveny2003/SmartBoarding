package com.example.smartboarding.room.dto;

import java.time.Instant;

public record RoomImageResponse(
		String imageId,
		String roomId,
		String propertyId,
		String imageUrl,
		String originalFileName,
		String contentType,
		Instant uploadedAt) {
}
