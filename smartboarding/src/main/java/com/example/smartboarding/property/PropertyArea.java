package com.example.smartboarding.property;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

public final class PropertyArea {
	public static final String VALIDATION_PATTERN =
			"^(Warakanatta|Iriyawetiya|Dalugama|Dippitigoda|Wewelduwa|Himbutuwegoda|Hunupitiya North|"
					+ "Hunupitiya South|Koholwila|Nungamugoda|Kelaniya|Galedanda|Wanawasala|Galborella|"
					+ "Pilapitiya|Sinharamulla|Petiyagoda)$";

	private static final Pattern VALIDATION = Pattern.compile(VALIDATION_PATTERN);

	private PropertyArea() {
	}

	public static boolean isValid(String area) {
		return area != null && VALIDATION.matcher(area).matches();
	}

	public static String cityFor(String area) {
		if (!isValid(area)) {
			throw new IllegalArgumentException("Select a valid property area.");
		}
		return "Kelaniya";
	}

	public static String referenceNameFor(String area) {
		cityFor(area);
		return area;
	}

	public static String formatAddress(String buildingNumber, String streetName, String area) {
		var normalizedBuildingNumber = cleanRequired(buildingNumber, "House or building number");
		var normalizedStreetName = cleanRequired(streetName, "Street name");
		var city = cityFor(area);
		var parts = new ArrayList<>(List.of(normalizedBuildingNumber, normalizedStreetName, area));
		if (!area.equals(city)) {
			parts.add(city);
		}
		return String.join(", ", parts);
	}

	private static String cleanRequired(String value, String fieldName) {
		if (value == null || value.isBlank()) {
			throw new IllegalArgumentException(fieldName + " is required.");
		}
		return value.trim();
	}
}
