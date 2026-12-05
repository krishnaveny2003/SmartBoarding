package com.example.smartboarding.facility;

import java.util.Collection;
import java.util.List;

import org.springframework.data.mongodb.repository.MongoRepository;

public interface FacilityRepository extends MongoRepository<Facility, String> {
	List<Facility> findByActiveTrueOrderByDisplayOrderAsc();

	List<Facility> findByNormalizedNameInAndActiveTrue(Collection<String> normalizedNames);

	List<Facility> findByNormalizedNameIn(Collection<String> normalizedNames);

	List<Facility> findAllByOrderByDisplayOrderAsc();
}
