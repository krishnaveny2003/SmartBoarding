package com.example.smartboarding.owner;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.bson.types.ObjectId;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.data.mongodb.repository.Update;

public interface OwnerProfileRepository extends MongoRepository<OwnerProfile, String> {
	boolean existsByNicNumberIgnoreCase(String nicNumber);

	Optional<OwnerProfile> findByUserId(ObjectId userId);

	@Query("{ 'userId': ?0, 'propertyId': null }")
	@Update("{ '$set': { 'propertyId': ?1 } }")
	long claimProperty(ObjectId userId, ObjectId propertyId);

	@Query("{ 'userId': ?0, 'propertyId': ?1 }")
	@Update("{ '$unset': { 'propertyId': '' } }")
	long releasePropertyClaim(ObjectId userId, ObjectId propertyId);

	List<OwnerProfile> findByUserIdIn(Collection<ObjectId> userIds);

	List<OwnerProfile> findByVerificationStatus(OwnerVerificationStatus verificationStatus);
}
