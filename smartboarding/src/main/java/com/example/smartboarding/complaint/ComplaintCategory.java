package com.example.smartboarding.complaint;

import java.util.Locale;

public enum ComplaintCategory {
	PROPERTY_ISSUE,
	OWNER_BEHAVIOUR,
	CLEANLINESS,
	FACILITY_ISSUE,
	PAYMENT_ISSUE,
	OTHER;

	public static ComplaintCategory fromInput(String value) {
		if (value == null || value.isBlank()) {
			throw new IllegalArgumentException("A complaint category is required.");
		}
		var normalized = value.trim().toUpperCase(Locale.ROOT);
		return switch (normalized) {
			case "PROPERTY_ISSUE", "SAFETY & SECURITY" -> PROPERTY_ISSUE;
			case "OWNER_BEHAVIOUR", "OWNER CONDUCT", "OWNER CONDUCT / BEHAVIOUR" -> OWNER_BEHAVIOUR;
			case "CLEANLINESS" -> CLEANLINESS;
			case "FACILITY_ISSUE", "MAINTENANCE", "WATER / ELECTRICITY / WI-FI MAINTENANCE" -> FACILITY_ISSUE;
			case "PAYMENT_ISSUE", "OVERCHARGING" -> PAYMENT_ISSUE;
			case "OTHER", "HOUSE RULES / QUIET HOURS" -> OTHER;
			default -> throw new IllegalArgumentException("Choose a supported complaint category.");
		};
	}
}
