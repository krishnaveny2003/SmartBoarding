package com.example.smartboarding.auth;

import java.util.Optional;

import org.springframework.data.mongodb.repository.MongoRepository;

public interface AuthChallengeRepository extends MongoRepository<AuthChallenge, String> {
	Optional<AuthChallenge> findByEmailAndPurpose(String email, OtpPurpose purpose);

	void deleteByEmailAndPurpose(String email, OtpPurpose purpose);
}
