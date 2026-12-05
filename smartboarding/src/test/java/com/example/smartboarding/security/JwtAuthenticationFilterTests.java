package com.example.smartboarding.security;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.web.AuthenticationEntryPoint;

class JwtAuthenticationFilterTests {
	@Test
	void publicRegistrationPaymentEndpointsBypassBearerTokenParsing() {
		var filter = new TestJwtAuthenticationFilter();
		var statusRequest = request("/api/payments/registration-status/cs_test_session");
		statusRequest.addHeader("Authorization", "Bearer expired-or-invalid");
		var checkoutRequest = request("/api/payments/registration-checkout");
		checkoutRequest.addHeader("Authorization", "Bearer expired-or-invalid");

		assertTrue(filter.shouldSkip(statusRequest));
		assertTrue(filter.shouldSkip(checkoutRequest));
	}

	@Test
	void protectedEndpointsStillPassThroughJwtAuthenticationFilter() {
		var filter = new TestJwtAuthenticationFilter();

		assertFalse(filter.shouldSkip(request("/api/notifications")));
	}

	private static MockHttpServletRequest request(String requestUri) {
		var request = new MockHttpServletRequest("GET", requestUri);
		request.setContextPath("/api");
		return request;
	}

	private static final class TestJwtAuthenticationFilter extends JwtAuthenticationFilter {
		private TestJwtAuthenticationFilter() {
			super(
					mock(JwtService.class),
					mock(MongoUserDetailsService.class),
					mock(RevokedAccessTokenRepository.class),
					mock(AuthenticationEntryPoint.class));
		}

		private boolean shouldSkip(MockHttpServletRequest request) {
			return super.shouldNotFilter(request);
		}
	}
}
