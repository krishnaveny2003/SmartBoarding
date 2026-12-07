package com.example.smartboarding.property;

import java.util.Locale;

public final class UniversityDistanceCalculator {
	public static final double KELANIYA_UNIVERSITY_LATITUDE = 6.9744;
	public static final double KELANIYA_UNIVERSITY_LONGITUDE = 79.9161;
	public static final String CALCULATION_TYPE = "HAVERSINE_STRAIGHT_LINE";

	private UniversityDistanceCalculator() {
	}

	public static double distanceKm(double latitude, double longitude) {
		validateCoordinates(latitude, longitude);
		var earthRadiusKm = 6371.0088;
		var latitudeDifference = Math.toRadians(KELANIYA_UNIVERSITY_LATITUDE - latitude);
		var longitudeDifference = Math.toRadians(KELANIYA_UNIVERSITY_LONGITUDE - longitude);
		var haversine = Math.sin(latitudeDifference / 2) * Math.sin(latitudeDifference / 2)
				+ Math.cos(Math.toRadians(latitude))
						* Math.cos(Math.toRadians(KELANIYA_UNIVERSITY_LATITUDE))
						* Math.sin(longitudeDifference / 2) * Math.sin(longitudeDifference / 2);
		return 2 * earthRadiusKm * Math.asin(Math.sqrt(Math.min(1, haversine)));
	}

	public static String formatNote(String referenceName, double distanceKm) {
		if (referenceName == null || referenceName.isBlank()
				|| !Double.isFinite(distanceKm) || distanceKm < 0) {
			throw new IllegalArgumentException("A valid area reference and distance are required.");
		}
		var distance = distanceKm < 1
				? Math.round(distanceKm * 1000) + " m"
				: String.format(Locale.ROOT, "%.1f km", distanceKm);
		return referenceName + ", approximately " + distance
				+ " straight-line to University of Kelaniya";
	}

	private static void validateCoordinates(double latitude, double longitude) {
		if (!Double.isFinite(latitude) || latitude < -90 || latitude > 90
				|| !Double.isFinite(longitude) || longitude < -180 || longitude > 180) {
			throw new IllegalArgumentException("Latitude and longitude must be valid geographic coordinates.");
		}
	}
}
