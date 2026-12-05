package com.example.smartboarding.facility;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.bson.types.ObjectId;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.example.smartboarding.property.Property;
import com.example.smartboarding.property.PropertyRepository;

@ExtendWith(MockitoExtension.class)
class PropertyFacilityMigrationTests {
	@Mock
	private PropertyRepository propertyRepository;

	@Mock
	private PropertyFacilityRepository propertyFacilityRepository;

	@Mock
	private PropertyFacilityService propertyFacilityService;

	@Test
	void backfillsFacilitiesAlreadyStoredOnProperties() {
		var propertyId = new ObjectId("507f1f77bcf86cd799439011");
		var property = new Property();
		property.setId(propertyId.toHexString());
		property.setAmenities(List.of("High-Speed Wi-Fi"));
		when(propertyRepository.findAll()).thenReturn(List.of(property));
		when(propertyFacilityRepository.existsByPropertyId(propertyId)).thenReturn(false);

		new PropertyFacilityMigration(propertyRepository, propertyFacilityRepository, propertyFacilityService).run(null);

		verify(propertyFacilityService).backfillForProperty(propertyId, List.of("High-Speed Wi-Fi"));
	}
}
