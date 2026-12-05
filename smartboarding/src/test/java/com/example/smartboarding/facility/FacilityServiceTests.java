package com.example.smartboarding.facility;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class FacilityServiceTests {
	@Mock
	private FacilityRepository facilityRepository;

	@Test
	void resolvesCaseInsensitiveSelectionsToCanonicalFacilityNames() {
		var wifi = facility("High-Speed Wi-Fi", "high-speed wi-fi", 0);
		when(facilityRepository.findByNormalizedNameInAndActiveTrue(List.of("high-speed wi-fi")))
				.thenReturn(List.of(wifi));

		var selected = new FacilityService(facilityRepository)
				.validateSelection(List.of("  HIGH-SPEED Wi-Fi  "));

		assertEquals(List.of("High-Speed Wi-Fi"), selected);
	}

	@Test
	void rejectsDuplicateFacilitySelectionsIgnoringCase() {
		var service = new FacilityService(facilityRepository);

		assertThrows(FacilityValidationException.class,
				() -> service.validateSelection(List.of("High-Speed Wi-Fi", " high-speed wi-fi ")));

		verify(facilityRepository, never()).findByNormalizedNameInAndActiveTrue(
				org.mockito.ArgumentMatchers.anyCollection());
	}

	@Test
	void rejectsFacilityNamesThatAreNotActiveInTheCatalog() {
		when(facilityRepository.findByNormalizedNameInAndActiveTrue(List.of("unknown facility")))
				.thenReturn(List.of());

		assertThrows(FacilityValidationException.class,
				() -> new FacilityService(facilityRepository).validateSelection(List.of("Unknown Facility")));
	}

	@Test
	void listsOnlyActiveFacilitiesInConfiguredOrder() {
		when(facilityRepository.findByActiveTrueOrderByDisplayOrderAsc())
				.thenReturn(List.of(facility("Wi-Fi", "wi-fi", 0), facility("Parking", "parking", 1)));

		var results = new FacilityService(facilityRepository).getAvailableFacilities();

		assertEquals(List.of("Wi-Fi", "Parking"), results.stream().map(result -> result.name()).toList());
	}

	private static Facility facility(String name, String normalizedName, int displayOrder) {
		var facility = new Facility();
		facility.setId("507f1f77bcf86cd799439011");
		facility.setName(name);
		facility.setNormalizedName(normalizedName);
		facility.setActive(true);
		facility.setDisplayOrder(displayOrder);
		return facility;
	}
}
