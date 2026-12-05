package com.example.smartboarding.property;

import java.util.Locale;

import com.example.smartboarding.user.UserGender;

public enum GenderPreference {
	MALE,
	FEMALE,
	MIXED;

	public boolean isCompatibleWith(UserGender studentGender) {
		if (studentGender == null) {
			return false;
		}
		return this == MIXED || this == switch (studentGender) {
			case MALE -> MALE;
			case FEMALE -> FEMALE;
		};
	}

	public static GenderPreference fromFrontend(String value) {
		if (value == null) {
			throw new IllegalArgumentException("Select an accommodation category.");
		}
		return switch (value.trim().toLowerCase(Locale.ROOT)) {
			case "male/boys", "male", "boys" -> MALE;
			case "female/girls", "female", "girls" -> FEMALE;
			case "any/mixed", "mixed", "any" -> MIXED;
			default -> throw new IllegalArgumentException("Select a valid accommodation category.");
		};
	}

	public String toFrontend() {
		return switch (this) {
			case MALE -> "Male/Boys";
			case FEMALE -> "Female/Girls";
			case MIXED -> "Any/Mixed";
		};
	}
}
