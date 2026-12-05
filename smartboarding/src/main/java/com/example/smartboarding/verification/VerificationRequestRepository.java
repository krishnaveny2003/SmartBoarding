package com.example.smartboarding.verification;

import java.util.List;
import java.util.Optional;

import org.bson.types.ObjectId;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface VerificationRequestRepository extends MongoRepository<VerificationRequest, String> {
	Optional<VerificationRequest> findFirstByOwnerIdOrderBySubmittedAtDesc(ObjectId ownerId);

	List<VerificationRequest> findAllByOrderBySubmittedAtDesc(Pageable pageable);

	boolean existsByOwnerIdAndElectricityBillImageUrl(ObjectId ownerId, String fileId);

	boolean existsByOwnerIdAndNicImageUrl(ObjectId ownerId, String fileId);
}
