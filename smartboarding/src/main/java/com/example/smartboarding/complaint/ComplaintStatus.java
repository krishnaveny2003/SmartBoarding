package com.example.smartboarding.complaint;

import java.util.Locale;

public enum ComplaintStatus {
	SUBMITTED,
	COMPLAINT_RECEIVED,
	RECEIVED,
	UNDER_REVIEW,
	PROCESSING,
	RESOLUTION_SUBMITTED,
	VERIFICATION,
	RESOLVED,
	COMPLETED,
	REOPENED,
	REJECTED;

	public static ComplaintStatus fromInput(String value) {
		if (value == null || value.isBlank()) {
			throw new IllegalArgumentException("A complaint status is required.");
		}
		var normalized = value.trim().toUpperCase(Locale.ROOT).replace(' ', '_');
		return switch (normalized) {
			case "SUBMITTED", "COMPLAINT_SUBMITTED", "OPEN" -> SUBMITTED;
			case "RECEIVED", "COMPLAINT_RECEIVED" -> RECEIVED;
			case "UNDER_REVIEW", "UNDER_INVESTIGATION", "PROCESSING" -> PROCESSING;
			case "RESOLUTION_SUBMITTED" -> RESOLUTION_SUBMITTED;
			case "VERIFICATION" -> VERIFICATION;
			case "RESOLVED", "COMPLETED" -> COMPLETED;
			case "REOPENED" -> REOPENED;
			case "REJECTED", "DISMISSED" -> REJECTED;
			default -> throw new IllegalArgumentException("Choose a supported complaint status.");
		};
	}

	public String toFrontend() {
		return switch (this) {
			case SUBMITTED -> "Submitted";
			case COMPLAINT_RECEIVED, RECEIVED -> "Received";
			case UNDER_REVIEW, PROCESSING -> "Processing";
			case RESOLUTION_SUBMITTED -> "Resolution Submitted";
			case VERIFICATION -> "Verification";
			case RESOLVED, COMPLETED -> "Completed";
			case REOPENED -> "Reopened";
			case REJECTED -> "Dismissed";
		};
	}
}
