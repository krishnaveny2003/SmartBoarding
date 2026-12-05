package com.example.smartboarding.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Base64;

import org.junit.jupiter.api.Test;

import com.example.smartboarding.user.User;
import com.example.smartboarding.user.UserRole;

import io.jsonwebtoken.ExpiredJwtException;

class JwtServiceTests {
	private static final String TEST_SECRET = Base64.getEncoder().encodeToString(
			"0123456789abcdef0123456789abcdef".getBytes());

	@Test
	void generatedTokenCarriesSubjectAndRole() {
		var service = new JwtService(TEST_SECRET, 60_000);
		var user = new User();
		user.setEmail("student@example.com");
		user.setRole(UserRole.STUDENT);

		var claims = service.parseClaims(service.generateAccessToken(user));

		assertEquals("student@example.com", claims.getSubject());
		assertEquals("STUDENT", claims.get("role", String.class));
	}

	@Test
	void expiredTokenIsRejected() throws InterruptedException {
		var service = new JwtService(TEST_SECRET, 1);
		var user = new User();
		user.setEmail("student@example.com");
		user.setRole(UserRole.STUDENT);
		var token = service.generateAccessToken(user);
		Thread.sleep(10);

		assertThrows(ExpiredJwtException.class, () -> service.parseClaims(token));
	}
}
