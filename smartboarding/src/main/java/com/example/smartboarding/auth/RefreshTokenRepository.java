package com.example.smartboarding.auth;

import java.util.List;
import java.util.Optional;

import org.bson.types.ObjectId;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface RefreshTokenRepository extends MongoRepository<RefreshToken, String> {
	Optional<RefreshToken> findByTokenHashAndUserId(String tokenHash, ObjectId userId);

	List<RefreshToken> findByUserId(ObjectId userId);

	void deleteByUserId(ObjectId userId);
}
