package com.example.smartboarding.security;

import java.time.Instant;
import java.util.Date;

import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.example.smartboarding.user.User;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;

@Service
public class JwtService {
	private static final String ISSUER = "smartboarding";
	private final SecretKey signingKey;
	private final long accessTokenExpirationMillis;

	public JwtService(
			@Value("${app.jwt.secret}") String secret,
			@Value("${app.jwt.access-token-expiration-ms:900000}") long accessTokenExpirationMillis) {
		if (secret == null || secret.isBlank()) {
			throw new IllegalStateException("Set JWT_SECRET to a base64-encoded key of at least 32 bytes.");
		}
		byte[] keyBytes;
		try {
			keyBytes = Decoders.BASE64.decode(secret);
		} catch (RuntimeException exception) {
			throw new IllegalStateException("JWT_SECRET must be valid base64.", exception);
		}
		if (keyBytes.length < 32) {
			throw new IllegalStateException("JWT_SECRET must decode to at least 32 bytes.");
		}
		if (accessTokenExpirationMillis <= 0) {
			throw new IllegalStateException("JWT access-token expiration must be positive.");
		}
		this.signingKey = Keys.hmacShaKeyFor(keyBytes);
		this.accessTokenExpirationMillis = accessTokenExpirationMillis;
	}

	public String generateAccessToken(User user) {
		var issuedAt = Instant.now();
		return Jwts.builder()
				.issuer(ISSUER)
				.subject(user.getEmail())
				.id(java.util.UUID.randomUUID().toString())
				.claim("role", user.getRole().name())
				.issuedAt(Date.from(issuedAt))
				.expiration(Date.from(issuedAt.plusMillis(accessTokenExpirationMillis)))
				.signWith(signingKey)
				.compact();
	}

	public Claims parseClaims(String token) {
		return Jwts.parser()
				.verifyWith(signingKey)
				.requireIssuer(ISSUER)
				.build()
				.parseSignedClaims(token)
				.getPayload();
	}
}
