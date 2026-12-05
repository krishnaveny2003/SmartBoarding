package com.example.smartboarding.property;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.bson.types.ObjectId;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface PropertyRepository extends MongoRepository<Property, String> {
	boolean existsByOwnerIdAndStatusNot(ObjectId ownerId, PropertyStatus status);

	Optional<Property> findFirstByOwnerIdOrderByCreatedAtAsc(ObjectId ownerId);

	List<Property> findByOwnerIdAndStatusNotOrderByCreatedAtDesc(ObjectId ownerId, PropertyStatus status);

	List<Property> findByStatusOrderByCreatedAtDesc(PropertyStatus status);

	List<Property> findByStatusAndOwnerIdInOrderByCreatedAtDesc(
			PropertyStatus status, Collection<ObjectId> ownerIds);

	List<Property> findByStatusNotOrderByCreatedAtDesc(PropertyStatus status);
}
