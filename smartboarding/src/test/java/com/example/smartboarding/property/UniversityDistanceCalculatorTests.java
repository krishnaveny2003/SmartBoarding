package com.example.smartboarding.property;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class UniversityDistanceCalculatorTests {
	@Test
	void calculatesZeroDistanceAtTheConfiguredUniversityReference() {
		assertEquals(0.0, UniversityDistanceCalculator.distanceKm(
				UniversityDistanceCalculator.KELANIYA_UNIVERSITY_LATITUDE,
				UniversityDistanceCalculator.KELANIYA_UNIVERSITY_LONGITUDE), 0.000001);
	}

	@Test
	void formatsProximityInMetresAndKilometres() {
		assertEquals(
				"Dalugama, approximately 500 m straight-line to University of Kelaniya",
				UniversityDistanceCalculator.formatNote("Dalugama", 0.5));
		assertEquals(
				"Warakanatta, approximately 1.2 km straight-line to University of Kelaniya",
				UniversityDistanceCalculator.formatNote("Warakanatta", 1.24));
	}

	@Test
	void rejectsInvalidCoordinates() {
		assertThrows(IllegalArgumentException.class,
				() -> UniversityDistanceCalculator.distanceKm(91, 79.9));
	}
}
