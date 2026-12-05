package com.example.smartboarding.property;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.bson.types.ObjectId;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface PropertyImageRepository extends MongoRepository<PropertyImage, String> {
	List<PropertyImage> findByPropertyIdOrderByDisplayOrderAsc(ObjectId propertyId);

	List<PropertyImage> findByPropertyIdIn(Collection<ObjectId> propertyIds);

	Optional<PropertyImage> findByIdAndPropertyId(String id, ObjectId propertyId);
}
