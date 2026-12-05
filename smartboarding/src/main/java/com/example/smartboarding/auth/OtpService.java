package com.example.smartboarding.auth;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.example.smartboarding.user.UserRepository;
import com.example.smartboarding.user.UserStatus;

@Service
public class OtpService {
	private static final SecureRandom RANDOM = new SecureRandom();

	private final AuthChallengeRepository challengeRepository;
	private final UserRepository userRepository;
	private final PasswordEncoder passwordEncoder;
	private final OtpEmailSender emailSender;
	private final Duration expiration;
	private final Duration resendInterval;
	private final int maximumResends;
	private final int maximumAttempts;

	public OtpService(
			AuthChallengeRepository challengeRepository,
			UserRepository userRepository,
			PasswordEncoder passwordEncoder,
			OtpEmailSender emailSender,
			@Value("${app.auth.otp.expiration-minutes:10}") long expirationMinutes,
			@Value("${app.auth.otp.resend-interval-seconds:60}") long resendIntervalSeconds,
			@Value("${app.auth.otp.max-resends:3}") int maximumResends,
			@Value("${app.auth.otp.max-attempts:5}") int maximumAttempts) {
		if (expirationMinutes <= 0 || resendIntervalSeconds < 0 || maximumResends < 0 || maximumAttempts <= 0) {
			throw new IllegalArgumentException("OTP policy values must be positive.");
		}
		this.challengeRepository = challengeRepository;
		this.userRepository = userRepository;
		this.passwordEncoder = passwordEncoder;
		this.emailSender = emailSender;
		this.expiration = Duration.ofMinutes(expirationMinutes);
		this.resendInterval = Duration.ofSeconds(resendIntervalSeconds);
		this.maximumResends = maximumResends;
		this.maximumAttempts = maximumAttempts;
	}

	public void sendEmailVerification(String email) {
		issue(email, OtpPurpose.EMAIL_VERIFICATION);
	}

	public void resendEmailVerification(String email) {
		var user = userRepository.findByEmailIgnoreCase(normalize(email));
		if (user.isPresent() && user.get().getStatus() == UserStatus.PENDING_VERIFICATION) {
			issue(email, OtpPurpose.EMAIL_VERIFICATION);
		}
	}

	public void requestPasswordReset(String email) {
		var user = userRepository.findByEmailIgnoreCase(normalize(email));
		if (user.isPresent() && user.get().getStatus() == UserStatus.ACTIVE && user.get().isEmailVerified()) {
			issue(email, OtpPurpose.PASSWORD_RESET);
		}
	}

	public void verify(String email, OtpPurpose purpose, String code) {
		var normalizedEmail = normalize(email);
		var challenge = challengeRepository.findByEmailAndPurpose(normalizedEmail, purpose)
				.orElseThrow(InvalidOtpException::new);
		var now = Instant.now();
		if (challenge.getExpiresAt() == null || !challenge.getExpiresAt().isAfter(now)
				|| challenge.getAttempts() >= maximumAttempts) {
			challengeRepository.delete(challenge);
			throw new InvalidOtpException();
		}
		if (!passwordEncoder.matches(code, challenge.getCodeHash())) {
			challenge.setAttempts(challenge.getAttempts() + 1);
			if (challenge.getAttempts() >= maximumAttempts) {
				challengeRepository.delete(challenge);
			} else {
				try {
					challengeRepository.save(challenge);
				} catch (OptimisticLockingFailureException | org.springframework.dao.DuplicateKeyException exception) {
					throw new OtpRateLimitException();
				}
			}
			throw new InvalidOtpException();
		}
	}

	public void consume(String email, OtpPurpose purpose) {
		challengeRepository.deleteByEmailAndPurpose(normalize(email), purpose);
	}

	private void issue(String email, OtpPurpose purpose) {
		var normalizedEmail = normalize(email);
		var now = Instant.now();
		var existing = challengeRepository.findByEmailAndPurpose(normalizedEmail, purpose);
		var challenge = existing.orElseGet(AuthChallenge::new);
		var isResend = existing.isPresent() && challenge.getExpiresAt() != null
				&& challenge.getExpiresAt().isAfter(now);
		if (isResend) {
			if (challenge.getLastSentAt() != null
					&& now.isBefore(challenge.getLastSentAt().plus(resendInterval))) {
				throw new OtpRateLimitException();
			}
			if (challenge.getResendCount() >= maximumResends) {
				throw new OtpRateLimitException();
			}
		}

		var code = String.format(Locale.ROOT, "%06d", RANDOM.nextInt(1_000_000));
		challenge.setEmail(normalizedEmail);
		challenge.setPurpose(purpose);
		challenge.setCodeHash(passwordEncoder.encode(code));
		challenge.setCreatedAt(now);
		challenge.setLastSentAt(now);
		challenge.setExpiresAt(now.plus(expiration));
		challenge.setAttempts(0);
		challenge.setResendCount(isResend ? challenge.getResendCount() + 1 : 0);
		challengeRepository.save(challenge);
		try {
			emailSender.send(normalizedEmail, code, purpose);
		} catch (EmailDeliveryException exception) {
			challengeRepository.delete(challenge);
			throw exception;
		}
	}

	private static String normalize(String email) {
		return email.trim().toLowerCase(Locale.ROOT);
	}
}
