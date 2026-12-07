package com.example.smartboarding.complaint.dto;

import java.time.Instant;

public record ComplaintEvidenceResponse(
		String objectPath,
		String contentType,
		String uploadedByRole,
		Instant uploadedAt) {
}
