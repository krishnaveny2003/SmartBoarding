package com.example.smartboarding.facility;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;

import org.bson.types.ObjectId;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PropertyFacilityServiceTests {
	@Mock
	private PropertyFacilityRepository propertyFacilityRepository;

	@Mock
	private FacilityService facilityService;

	@Test
	void persistsSelectedFacilityLinksByPropertyAndCatalogIds() {
		var propertyId = new ObjectId("507f1f77bcf86cd799439011");
		var facility = new Facility();
		facility.setId("507f1f77bcf86cd799439012");
		facility.setName("High-Speed Wi-Fi");
		when(facilityService.resolveSelection(List.of("High-Speed Wi-Fi"))).thenReturn(List.of(facility));
		var savedRelations = new ArrayList<PropertyFacility>();
		when(propertyFacilityRepository.saveAll(anyList())).thenAnswer(invocation -> {
			List<PropertyFacility> relations = invocation.getArgument(0);
			savedRelations.addAll(relations);
			return relations;
		});

		new PropertyFacilityService(propertyFacilityRepository, facilityService)
				.replaceForProperty(propertyId, List.of("High-Speed Wi-Fi"));

		verify(propertyFacilityRepository).deleteByPropertyId(propertyId);
		verify(propertyFacilityRepository).saveAll(anyList());
		assertEquals(1, savedRelations.size());
		assertEquals(propertyId, savedRelations.get(0).getPropertyId());
		assertEquals("507f1f77bcf86cd799439012", savedRelations.get(0).getFacilityId());
		assertEquals("High-Speed Wi-Fi", savedRelations.get(0).getFacilityName());
	}

	@Test
	void backfillsLegacyFacilityNamesEvenWhenCatalogEntriesAreInactive() {
		var propertyId = new ObjectId("507f1f77bcf86cd799439011");
		var facility = new Facility();
		facility.setId("507f1f77bcf86cd799439012");
		facility.setName("High-Speed Wi-Fi");
		facility.setNormalizedName("high-speed wi-fi");
		when(facilityService.findStoredFacilities(List.of("High-Speed Wi-Fi"))).thenReturn(List.of(facility));
		var savedRelations = new ArrayList<PropertyFacility>();
		when(propertyFacilityRepository.saveAll(anyList())).thenAnswer(invocation -> {
			List<PropertyFacility> relations = invocation.getArgument(0);
			savedRelations.addAll(relations);
			return relations;
		});

		new PropertyFacilityService(propertyFacilityRepository, facilityService)
				.backfillForProperty(propertyId, List.of("High-Speed Wi-Fi"));

		verify(propertyFacilityRepository).saveAll(anyList());
		assertEquals("507f1f77bcf86cd799439012", savedRelations.get(0).getFacilityId());
		assertEquals("High-Speed Wi-Fi", savedRelations.get(0).getFacilityName());
	}
}
