package com.example.smartboarding.auth;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.example.smartboarding.user.User;
import com.example.smartboarding.user.UserRepository;
import com.example.smartboarding.user.UserStatus;

@ExtendWith(MockitoExtension.class)
class OtpServiceTests {
	@Mock
	private AuthChallengeRepository challengeRepository;

	@Mock
	private UserRepository userRepository;

	@Mock
	private PasswordEncoder passwordEncoder;

	@Mock
	private OtpEmailSender emailSender;

	@Test
	void issuesSixDigitOtpAndPersistsOnlyItsHash() {
		when(passwordEncoder.encode(anyString())).thenReturn("bcrypt-hash");

		service().sendEmailVerification(" Person@Example.com ");

		var code = ArgumentCaptor.forClass(String.class);
		verify(passwordEncoder).encode(code.capture());
		verify(emailSender).send("person@example.com", code.getValue(), OtpPurpose.EMAIL_VERIFICATION);
		var challenge = ArgumentCaptor.forClass(AuthChallenge.class);
		verify(challengeRepository).save(challenge.capture());
		assertNotEquals(code.getValue(), challenge.getValue().getCodeHash());
	}

	@Test
	void acceptsCorrectCodeForAnUnexpiredChallenge() {
		var challenge = challenge(0, Instant.now().plusSeconds(120));
		when(challengeRepository.findByEmailAndPurpose("person@example.com", OtpPurpose.EMAIL_VERIFICATION))
				.thenReturn(Optional.of(challenge));
		when(passwordEncoder.matches("123456", "stored-hash")).thenReturn(true);

		assertDoesNotThrow(() ->
				service().verify(" Person@Example.com ", OtpPurpose.EMAIL_VERIFICATION, "123456"));
	}

	@Test
	void rejectsIncorrectCodeAndPersistsAttemptCount() {
		var challenge = challenge(0, Instant.now().plusSeconds(120));
		when(challengeRepository.findByEmailAndPurpose("person@example.com", OtpPurpose.EMAIL_VERIFICATION))
				.thenReturn(Optional.of(challenge));
		when(passwordEncoder.matches("000000", "stored-hash")).thenReturn(false);
		when(challengeRepository.save(challenge)).thenReturn(challenge);

		assertThrows(InvalidOtpException.class,
				() -> service().verify("person@example.com", OtpPurpose.EMAIL_VERIFICATION, "000000"));

		assertEquals(1, challenge.getAttempts());
		verify(challengeRepository).save(challenge);
	}

	@Test
	void rejectsExpiredCodeAndDeletesItsChallenge() {
		var challenge = challenge(0, Instant.now().minusSeconds(1));
		when(challengeRepository.findByEmailAndPurpose("person@example.com", OtpPurpose.EMAIL_VERIFICATION))
				.thenReturn(Optional.of(challenge));

		assertThrows(InvalidOtpException.class,
				() -> service().verify("person@example.com", OtpPurpose.EMAIL_VERIFICATION, "123456"));

		verify(challengeRepository).delete(challenge);
	}

	@Test
	void resendAfterCooldownReplacesCodeAndTheReplacementVerifies() {
		var user = new User();
		user.setStatus(UserStatus.PENDING_VERIFICATION);
		var challenge = challenge(0, Instant.now().plusSeconds(600));
		challenge.setLastSentAt(Instant.now().minusSeconds(61));
		when(userRepository.findByEmailIgnoreCase("person@example.com")).thenReturn(Optional.of(user));
		when(challengeRepository.findByEmailAndPurpose("person@example.com", OtpPurpose.EMAIL_VERIFICATION))
				.thenReturn(Optional.of(challenge));
		when(challengeRepository.save(any(AuthChallenge.class)))
				.thenAnswer(invocation -> invocation.getArgument(0));
		when(passwordEncoder.encode(anyString())).thenReturn("replacement-hash");

		service().resendEmailVerification(" Person@Example.com ");

		var sentCode = ArgumentCaptor.forClass(String.class);
		verify(emailSender).send(
				eq("person@example.com"), sentCode.capture(), eq(OtpPurpose.EMAIL_VERIFICATION));
		assertEquals(1, challenge.getResendCount());
		assertEquals("replacement-hash", challenge.getCodeHash());
		when(passwordEncoder.matches(sentCode.getValue(), "replacement-hash")).thenReturn(true);

		assertDoesNotThrow(() ->
				service().verify("person@example.com", OtpPurpose.EMAIL_VERIFICATION, sentCode.getValue()));
	}

	@Test
	void removesChallengeWhenEmailDeliveryFails() {
		when(passwordEncoder.encode(anyString())).thenReturn("stored-hash");
		org.mockito.Mockito.doThrow(new EmailDeliveryException("Unable to deliver the verification email."))
				.when(emailSender).send(anyString(), anyString(), eq(OtpPurpose.EMAIL_VERIFICATION));

		assertThrows(EmailDeliveryException.class,
				() -> service().sendEmailVerification("person@example.com"));

		var savedChallenge = ArgumentCaptor.forClass(AuthChallenge.class);
		verify(challengeRepository).save(savedChallenge.capture());
		verify(challengeRepository).delete(savedChallenge.getValue());
	}

	@Test
	void deletesChallengeAfterFinalFailedAttempt() {
		var challenge = new AuthChallenge();
		challenge.setEmail("person@example.com");
		challenge.setPurpose(OtpPurpose.EMAIL_VERIFICATION);
		challenge.setCodeHash("stored-hash");
		challenge.setExpiresAt(Instant.now().plusSeconds(120));
		challenge.setAttempts(4);
		when(challengeRepository.findByEmailAndPurpose("person@example.com", OtpPurpose.EMAIL_VERIFICATION))
				.thenReturn(Optional.of(challenge));
		when(passwordEncoder.matches("123456", "stored-hash")).thenReturn(false);

		assertThrows(InvalidOtpException.class,
				() -> service().verify("person@example.com", OtpPurpose.EMAIL_VERIFICATION, "123456"));

		verify(challengeRepository).delete(challenge);
		verify(challengeRepository, never()).save(any(AuthChallenge.class));
	}

	@Test
	void enforcesResendCooldown() {
		var user = new User();
		user.setStatus(UserStatus.PENDING_VERIFICATION);
		var challenge = new AuthChallenge();
		challenge.setEmail("person@example.com");
		challenge.setPurpose(OtpPurpose.EMAIL_VERIFICATION);
		challenge.setLastSentAt(Instant.now());
		challenge.setExpiresAt(Instant.now().plusSeconds(600));
		when(userRepository.findByEmailIgnoreCase("person@example.com")).thenReturn(Optional.of(user));
		when(challengeRepository.findByEmailAndPurpose("person@example.com", OtpPurpose.EMAIL_VERIFICATION))
				.thenReturn(Optional.of(challenge));

		assertThrows(OtpRateLimitException.class, () -> service().resendEmailVerification("person@example.com"));

		verify(emailSender, never()).send(anyString(), anyString(), any(OtpPurpose.class));
	}

	private OtpService service() {
		return new OtpService(
				challengeRepository, userRepository, passwordEncoder, emailSender, 10, 60, 3, 5);
	}

	private static AuthChallenge challenge(int attempts, Instant expiresAt) {
		var challenge = new AuthChallenge();
		challenge.setEmail("person@example.com");
		challenge.setPurpose(OtpPurpose.EMAIL_VERIFICATION);
		challenge.setCodeHash("stored-hash");
		challenge.setExpiresAt(expiresAt);
		challenge.setAttempts(attempts);
		return challenge;
	}
}
