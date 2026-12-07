package com.example.smartboarding.complaint.dto;

import java.time.Instant;

public record ComplaintStatusHistoryResponse(
		String status,
		String actorRole,
		String actorName,
		String notes,
		Instant changedAt) {
}
