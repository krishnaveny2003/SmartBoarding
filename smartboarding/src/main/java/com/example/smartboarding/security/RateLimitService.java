package com.example.smartboarding.security;

import java.time.Duration;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import com.example.smartboarding.config.RateLimitProperties;

import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.ConsumptionProbe;
import io.github.bucket4j.Refill;

@Service
public class RateLimitService {
	public enum Category {
		LOGIN, STUDENT_REGISTRATION, OWNER_REGISTRATION, OTP_RESEND, OTP_VERIFY,
		PASSWORD_RECOVERY, SEARCH, BOOKING, AI, GENERAL
	}

	private final RateLimitProperties properties;
	private final Map<String, Entry> buckets = new ConcurrentHashMap<>();

	public RateLimitService(RateLimitProperties properties) {
		this.properties = properties;
	}

	public ConsumptionProbe tryConsume(Category category, String identity) {
		if (!properties.isEnabled()) {
			return null;
		}
		if (buckets.size() >= properties.getMaxEntries()) {
			evictOldest();
		}
		String key = category.name() + ":" + identity;
		var entry = buckets.computeIfAbsent(key, ignored -> new Entry(createBucket(category)));
		entry.lastAccessNanos = System.nanoTime();
		return entry.bucket.tryConsumeAndReturnRemaining(1);
	}

	@Scheduled(fixedDelayString = "${app.rate-limit.cleanup-interval-seconds:60}000")
	public void cleanup() {
		long now = System.nanoTime();
		long idleNanos = Duration.ofSeconds(Math.max(60, properties.getCleanupIntervalSeconds())).toNanos();
		Iterator<Map.Entry<String, Entry>> iterator = buckets.entrySet().iterator();
		while (iterator.hasNext()) {
			var entry = iterator.next().getValue();
			if (now - entry.lastAccessNanos > idleNanos) {
				iterator.remove();
			}
		}
	}

	private Bucket createBucket(Category category) {
		var policy = switch (category) {
			case LOGIN -> properties.getLogin();
			case STUDENT_REGISTRATION, OWNER_REGISTRATION -> properties.getRegister();
			case OTP_RESEND -> properties.getOtpResend();
			case OTP_VERIFY -> properties.getOtpVerify();
			case PASSWORD_RECOVERY -> properties.getPasswordRecovery();
			case SEARCH -> properties.getSearch();
			case BOOKING -> properties.getBooking();
			case AI -> properties.getAi();
			case GENERAL -> properties.getGeneral();
		};
		int capacity = Math.max(1, policy.getCapacity());
		Duration refill = policy.getRefillSeconds() > 0
				? Duration.ofSeconds(policy.getRefillSeconds())
				: Duration.ofMinutes(Math.max(1, policy.getRefillMinutes()));
		Bandwidth limit = Bandwidth.classic(capacity, Refill.greedy(capacity, refill));
		return Bucket.builder().addLimit(limit).build();
	}

	private void evictOldest() {
		String oldestKey = null;
		long oldestAccess = Long.MAX_VALUE;
		for (var entry : buckets.entrySet()) {
			if (entry.getValue().lastAccessNanos < oldestAccess) {
				oldestAccess = entry.getValue().lastAccessNanos;
				oldestKey = entry.getKey();
			}
		}
		if (oldestKey != null) {
			buckets.remove(oldestKey);
		}
	}

	private static final class Entry {
		private final Bucket bucket;
		private volatile long lastAccessNanos;

		private Entry(Bucket bucket) {
			this.bucket = bucket;
			this.lastAccessNanos = System.nanoTime();
		}
	}
}
