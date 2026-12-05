package com.example.smartboarding.facility;

import java.text.Normalizer;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.example.smartboarding.facility.dto.FacilityResponse;

@Service
public class FacilityService {
	private final FacilityRepository facilityRepository;

	public FacilityService(FacilityRepository facilityRepository) {
		this.facilityRepository = facilityRepository;
	}

	public List<FacilityResponse> getAvailableFacilities() {
		return facilityRepository.findByActiveTrueOrderByDisplayOrderAsc().stream()
				.map(facility -> new FacilityResponse(facility.getId(), facility.getName()))
				.toList();
	}

	public List<String> validateSelection(List<String> requestedNames) {
		return resolveSelection(requestedNames).stream().map(Facility::getName).toList();
	}

	public List<Facility> resolveSelection(List<String> requestedNames) {
		if (requestedNames == null || requestedNames.isEmpty()) {
			return List.of();
		}
		var normalizedNames = requestedNames.stream()
				.map(FacilityService::normalize)
				.toList();
		if (normalizedNames.stream().anyMatch(String::isBlank)
				|| new HashSet<>(normalizedNames).size() != normalizedNames.size()) {
			throw new FacilityValidationException("Facilities must be valid and cannot contain duplicates.");
		}

		var facilitiesByName = new HashMap<String, Facility>();
		facilityRepository.findByNormalizedNameInAndActiveTrue(normalizedNames)
				.forEach(facility -> facilitiesByName.put(facility.getNormalizedName(), facility));
		if (facilitiesByName.size() != normalizedNames.size()) {
			throw new FacilityValidationException("Select only facilities currently available in the catalog.");
		}
		return normalizedNames.stream().map(facilitiesByName::get).toList();
	}

	public List<Facility> findStoredFacilities(List<String> names) {
		if (names == null || names.isEmpty()) {
			return List.of();
		}
		var normalizedNames = names.stream()
				.filter(java.util.Objects::nonNull)
				.map(FacilityService::normalize)
				.filter(name -> !name.isBlank())
				.distinct()
				.toList();
		return normalizedNames.isEmpty()
				? List.of()
				: facilityRepository.findByNormalizedNameIn(normalizedNames);
	}

	static String normalize(String value) {
		if (value == null) {
			return "";
		}
		return Normalizer.normalize(value.trim(), Normalizer.Form.NFKC)
				.replaceAll("\\s+", " ")
				.toLowerCase(Locale.ROOT);
	}
}
