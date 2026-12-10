package com.example.smartboarding.security;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import com.example.smartboarding.config.RateLimitProperties;

class RateLimitServiceTests {
	@Test
	void loginLimitIsPerIdentityAndRefills() throws Exception {
		var properties = propertiesWithLoginCapacity(2);
		var service = new RateLimitService(properties);

		assertTrue(service.tryConsume(RateLimitService.Category.LOGIN, "ip:192.0.2.10").isConsumed());
		assertTrue(service.tryConsume(RateLimitService.Category.LOGIN, "ip:192.0.2.10").isConsumed());
		assertFalse(service.tryConsume(RateLimitService.Category.LOGIN, "ip:192.0.2.10").isConsumed());

		assertTrue(service.tryConsume(RateLimitService.Category.LOGIN, "ip:192.0.2.11").isConsumed());

		Thread.sleep(1_100);
		assertTrue(service.tryConsume(RateLimitService.Category.LOGIN, "ip:192.0.2.10").isConsumed());
	}

	@Test
	void sensitiveCategoriesHaveIndependentBuckets() {
		var properties = propertiesWithLoginCapacity(1);
		var service = new RateLimitService(properties);

		assertTrue(service.tryConsume(RateLimitService.Category.OTP_RESEND, "ip:198.51.100.1").isConsumed());
		assertFalse(service.tryConsume(RateLimitService.Category.OTP_RESEND, "ip:198.51.100.1").isConsumed());
		assertTrue(service.tryConsume(RateLimitService.Category.OTP_VERIFY, "ip:198.51.100.1").isConsumed());
		assertTrue(service.tryConsume(RateLimitService.Category.SEARCH, "ip:198.51.100.1").isConsumed());
		assertTrue(service.tryConsume(RateLimitService.Category.BOOKING, "user:user-1").isConsumed());
		assertTrue(service.tryConsume(RateLimitService.Category.BOOKING, "user:user-2").isConsumed());
		assertTrue(service.tryConsume(RateLimitService.Category.AI, "user:user-1").isConsumed());
		assertTrue(service.tryConsume(RateLimitService.Category.GENERAL, "ip:198.51.100.1").isConsumed());
	}

	private static RateLimitProperties propertiesWithLoginCapacity(int capacity) {
		var properties = new RateLimitProperties();
		properties.setMaxEntries(100);
		properties.getLogin().setCapacity(capacity);
		properties.getLogin().setRefillSeconds(1);
		properties.getOtpResend().setCapacity(1);
		properties.getOtpResend().setRefillSeconds(1);
		properties.getOtpVerify().setCapacity(1);
		properties.getOtpVerify().setRefillSeconds(1);
		properties.getSearch().setCapacity(1);
		properties.getSearch().setRefillSeconds(1);
		properties.getBooking().setCapacity(1);
		properties.getBooking().setRefillSeconds(1);
		properties.getAi().setCapacity(1);
		properties.getAi().setRefillSeconds(1);
		properties.getGeneral().setCapacity(1);
		properties.getGeneral().setRefillSeconds(1);
		return properties;
	}
}
