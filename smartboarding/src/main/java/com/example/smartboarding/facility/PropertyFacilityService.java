package com.example.smartboarding.facility;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;

import org.bson.types.ObjectId;
import org.springframework.stereotype.Service;

@Service
public class PropertyFacilityService {
	private final PropertyFacilityRepository propertyFacilityRepository;
	private final FacilityService facilityService;

	public PropertyFacilityService(
			PropertyFacilityRepository propertyFacilityRepository,
			FacilityService facilityService) {
		this.propertyFacilityRepository = propertyFacilityRepository;
		this.facilityService = facilityService;
	}

	public void replaceForProperty(ObjectId propertyId, List<String> facilityNames) {
		var selectedFacilities = facilityService.resolveSelection(facilityNames);
		var now = Instant.now();
		var relations = selectedFacilities.stream()
				.map(facility -> relation(propertyId, facility.getId(), facility.getName(), now))
				.toList();
		replace(propertyId, relations);
	}

	public void backfillForProperty(ObjectId propertyId, List<String> storedNames) {
		var names = storedNames == null ? List.<String>of() : storedNames;
		var facilitiesByName = new HashMap<String, Facility>();
		facilityService.findStoredFacilities(names)
				.forEach(facility -> facilitiesByName.put(facility.getNormalizedName(), facility));
		var seenNames = new HashSet<String>();
		var now = Instant.now();
		var relations = new ArrayList<PropertyFacility>();
		for (var storedName : names) {
			if (storedName == null || storedName.isBlank()) {
				continue;
			}
			var normalizedName = FacilityService.normalize(storedName);
			if (!seenNames.add(normalizedName)) {
				continue;
			}
			var facility = facilitiesByName.get(normalizedName);
			relations.add(relation(
					propertyId,
					facility == null ? null : facility.getId(),
					facility == null ? storedName.trim() : facility.getName(),
					now));
		}
		replace(propertyId, relations);
	}

	public void deleteForProperty(ObjectId propertyId) {
		propertyFacilityRepository.deleteByPropertyId(propertyId);
	}

	private void replace(ObjectId propertyId, List<PropertyFacility> relations) {
		propertyFacilityRepository.deleteByPropertyId(propertyId);
		if (!relations.isEmpty()) {
			propertyFacilityRepository.saveAll(relations);
		}
	}

	private static PropertyFacility relation(
			ObjectId propertyId,
			String facilityId,
			String facilityName,
			Instant createdAt) {
		var relation = new PropertyFacility();
		relation.setPropertyId(propertyId);
		relation.setFacilityId(facilityId);
		relation.setFacilityName(facilityName);
		relation.setCreatedAt(createdAt);
		return relation;
	}
}
