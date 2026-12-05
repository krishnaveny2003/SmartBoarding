package com.example.smartboarding.security;

import org.springframework.data.mongodb.repository.MongoRepository;

public interface RevokedAccessTokenRepository extends MongoRepository<RevokedAccessToken, String> {
}
