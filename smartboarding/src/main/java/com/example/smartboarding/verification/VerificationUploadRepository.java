package com.example.smartboarding.verification;

import java.time.Instant;
import java.util.List;

import org.bson.types.ObjectId;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface VerificationUploadRepository extends MongoRepository<VerificationUpload, String> {
	List<VerificationUpload> findByExpiresAtBefore(Instant expiresAt);

	List<VerificationUpload> findByStoragePathIsNull();

	List<VerificationUpload> findByOwnerIdAndPurpose(ObjectId ownerId, String purpose);
}
