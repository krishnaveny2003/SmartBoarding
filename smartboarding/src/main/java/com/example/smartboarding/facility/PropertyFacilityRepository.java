package com.example.smartboarding.facility;

import java.util.List;

import org.bson.types.ObjectId;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface PropertyFacilityRepository extends MongoRepository<PropertyFacility, String> {
	List<PropertyFacility> findByPropertyId(ObjectId propertyId);

	boolean existsByPropertyId(ObjectId propertyId);

	void deleteByPropertyId(ObjectId propertyId);
}
