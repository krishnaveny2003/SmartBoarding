package com.example.smartboarding.auth;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;

import org.bson.types.ObjectId;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;

import com.example.smartboarding.user.User;
import com.example.smartboarding.user.UserRepository;
import com.example.smartboarding.user.UserStatus;

@Service
public class RefreshTokenService {
	private static final SecureRandom RANDOM = new SecureRandom();

	private final RefreshTokenRepository refreshTokenRepository;
	private final UserRepository userRepository;
	private final MongoTemplate mongoTemplate;
	private final long expirationMillis;

	public RefreshTokenService(
			RefreshTokenRepository refreshTokenRepository,
			UserRepository userRepository,
			MongoTemplate mongoTemplate,
			@Value("${app.jwt.refresh-token-expiration-ms:2592000000}") long expirationMillis) {
		if (expirationMillis <= 0) {
			throw new IllegalArgumentException("Refresh-token expiration must be positive.");
		}
		this.refreshTokenRepository = refreshTokenRepository;
		this.userRepository = userRepository;
		this.mongoTemplate = mongoTemplate;
		this.expirationMillis = expirationMillis;
	}

	public String issue(User user) {
		var rawToken = generateToken();
		var now = Instant.now();
		var storedToken = new RefreshToken();
		storedToken.setTokenHash(hash(rawToken));
		storedToken.setUserId(new ObjectId(user.getId()));
		storedToken.setCreatedAt(now);
		storedToken.setExpiresAt(now.plusMillis(expirationMillis));
		refreshTokenRepository.save(storedToken);
		return rawToken;
	}

	public User consume(String rawToken) {
		if (rawToken == null || rawToken.isBlank()) {
			throw new InvalidRefreshTokenException();
		}
		var tokenHash = hash(rawToken);
		var now = Instant.now();
		var storedToken = mongoTemplate.findAndRemove(
				Query.query(Criteria.where("_id").is(tokenHash).and("expiresAt").gt(now)),
				RefreshToken.class);
		if (storedToken == null) {
			throw new InvalidRefreshTokenException();
		}
		var user = userRepository.findById(storedToken.getUserId().toHexString())
				.orElseThrow(InvalidRefreshTokenException::new);
		if (user.getStatus() != UserStatus.ACTIVE || !user.isEmailVerified()) {
			throw new InvalidRefreshTokenException();
		}
		return user;
	}

	public void revoke(String rawToken, String userId) {
		if (rawToken == null || rawToken.isBlank()) {
			return;
		}
		var id = new ObjectId(userId);
		refreshTokenRepository.findByTokenHashAndUserId(hash(rawToken), id)
				.ifPresent(refreshTokenRepository::delete);
	}

	public void revokeAll(String userId) {
		refreshTokenRepository.deleteByUserId(new ObjectId(userId));
	}

	private static String generateToken() {
		var bytes = new byte[32];
		RANDOM.nextBytes(bytes);
		return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
	}

	private static String hash(String token) {
		try {
			var digest = MessageDigest.getInstance("SHA-256")
					.digest(token.getBytes(StandardCharsets.UTF_8));
			return HexFormat.of().formatHex(digest);
		} catch (NoSuchAlgorithmException exception) {
			throw new IllegalStateException("SHA-256 is unavailable.", exception);
		}
	}
}
