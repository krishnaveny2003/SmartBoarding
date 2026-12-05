package com.example.smartboarding.facility;

import org.bson.types.ObjectId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import com.example.smartboarding.property.PropertyRepository;

@Component
public class PropertyFacilityMigration implements ApplicationRunner {
	private static final Logger LOGGER = LoggerFactory.getLogger(PropertyFacilityMigration.class);

	private final PropertyRepository propertyRepository;
	private final PropertyFacilityRepository propertyFacilityRepository;
	private final PropertyFacilityService propertyFacilityService;

	public PropertyFacilityMigration(
			PropertyRepository propertyRepository,
			PropertyFacilityRepository propertyFacilityRepository,
			PropertyFacilityService propertyFacilityService) {
		this.propertyRepository = propertyRepository;
		this.propertyFacilityRepository = propertyFacilityRepository;
		this.propertyFacilityService = propertyFacilityService;
	}

	@Override
	public void run(ApplicationArguments arguments) {
		var migrated = 0;
		for (var property : propertyRepository.findAll()) {
			if (property.getAmenities() == null || property.getAmenities().isEmpty()) {
				continue;
			}
			if (property.getId() == null || !ObjectId.isValid(property.getId())) {
				LOGGER.warn("Skipping facility migration for property with invalid ID.");
				continue;
			}
			var propertyId = new ObjectId(property.getId());
			if (propertyFacilityRepository.existsByPropertyId(propertyId)) {
				continue;
			}
			propertyFacilityService.backfillForProperty(propertyId, property.getAmenities());
			migrated++;
		}
		if (migrated > 0) {
			LOGGER.info("Backfilled facility links for {} properties.", migrated);
		}
	}
}
