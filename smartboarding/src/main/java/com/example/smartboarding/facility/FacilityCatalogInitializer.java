package com.example.smartboarding.facility;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Component
public class FacilityCatalogInitializer implements ApplicationRunner {
	private static final List<String> DEFAULT_FACILITIES = List.of(
			"High-Speed Wi-Fi",
			"Attached Bathroom",
			"Study Desk & Chair",
			"Air Conditioning",
			"Ceiling Fan",
			"Shared Kitchen",
			"Washing Machine",
			"RO Drinking Water",
			"CCTV Security 24/7",
			"Vehicle Parking",
			"Hot Water Geyser",
			"Separate Electricity Meter");

	private final FacilityRepository facilityRepository;

	public FacilityCatalogInitializer(FacilityRepository facilityRepository) {
		this.facilityRepository = facilityRepository;
	}

	@Override
	public void run(ApplicationArguments arguments) {
		Set<String> existing = facilityRepository.findAll().stream()
				.flatMap(facility -> java.util.stream.Stream.of(
						facility.getNormalizedName(),
						FacilityService.normalize(facility.getName())))
				.filter(java.util.Objects::nonNull)
				.collect(Collectors.toSet());
		var now = Instant.now();
		var missing = new java.util.ArrayList<Facility>();
		for (int index = 0; index < DEFAULT_FACILITIES.size(); index++) {
			var name = DEFAULT_FACILITIES.get(index);
			var normalizedName = FacilityService.normalize(name);
			if (!existing.contains(normalizedName)) {
				var facility = new Facility();
				facility.setName(name);
				facility.setNormalizedName(normalizedName);
				facility.setActive(true);
				facility.setDisplayOrder(index);
				facility.setCreatedAt(now);
				facility.setUpdatedAt(now);
				missing.add(facility);
			}
		}
		if (!missing.isEmpty()) {
			facilityRepository.saveAll(missing);
		}
	}
}
