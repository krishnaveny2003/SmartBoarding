package com.example.smartboarding.complaint;

import java.util.Locale;

public enum ComplaintStatus {
	SUBMITTED,
	UNDER_REVIEW,
	RESOLVED,
	REJECTED;

	public static ComplaintStatus fromInput(String value) {
		if (value == null || value.isBlank()) {
			throw new IllegalArgumentException("A complaint status is required.");
		}
		var normalized = value.trim().toUpperCase(Locale.ROOT).replace(' ', '_');
		return switch (normalized) {
			case "SUBMITTED", "OPEN" -> SUBMITTED;
			case "UNDER_REVIEW", "UNDER_INVESTIGATION" -> UNDER_REVIEW;
			case "RESOLVED" -> RESOLVED;
			case "REJECTED", "DISMISSED" -> REJECTED;
			default -> throw new IllegalArgumentException("Choose a supported complaint status.");
		};
	}

	public String toFrontend() {
		return switch (this) {
			case SUBMITTED -> "Submitted";
			case UNDER_REVIEW -> "Under Investigation";
			case RESOLVED -> "Resolved";
			case REJECTED -> "Dismissed";
		};
	}
}
