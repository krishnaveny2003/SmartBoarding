package com.example.smartboarding.verification.dto;

import java.time.Instant;

public record VerificationResponse(
		String id,
		String ownerId,
		String ownerName,
		String ownerEmail,
		String ownerPhone,
		String nic,
		String propertyAddress,
		String electricityAccount,
		Instant submittedAt,
		String status,
		String reviewNotes,
		String reviewedBy,
		Instant reviewedAt,
		String documentUrl,
		String nicImageUrl,
		String houseDeedUrl,
		boolean ownerAvailable) {
}
