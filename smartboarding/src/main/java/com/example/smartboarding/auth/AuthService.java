package com.example.smartboarding.auth;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Locale;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.example.smartboarding.auth.dto.AuthSessionResponse;
import com.example.smartboarding.auth.dto.EmailRequest;
import com.example.smartboarding.auth.dto.LoginRequest;
import com.example.smartboarding.auth.dto.OwnerRegistrationRequest;
import com.example.smartboarding.auth.dto.RegistrationResponse;
import com.example.smartboarding.auth.dto.ResetPasswordRequest;
import com.example.smartboarding.auth.dto.StudentRegistrationRequest;
import com.example.smartboarding.auth.dto.UserResponse;
import com.example.smartboarding.auth.dto.VerifyOtpRequest;
import com.example.smartboarding.property.PropertyArea;
import com.example.smartboarding.property.PropertyService;
import com.example.smartboarding.property.dto.PropertyCreateRequest;
import com.example.smartboarding.audit.AuditService;
import com.example.smartboarding.security.JwtService;
import com.example.smartboarding.security.RevokedAccessToken;
import com.example.smartboarding.security.RevokedAccessTokenRepository;
import com.example.smartboarding.security.UserPrincipal;
import com.example.smartboarding.owner.OwnerProfile;
import com.example.smartboarding.owner.OwnerProfileRepository;
import com.example.smartboarding.owner.OwnerVerificationStatus;
import com.example.smartboarding.auth.dto.EmailVerificationResponse;
import com.example.smartboarding.user.User;
import com.example.smartboarding.user.UserGender;
import com.example.smartboarding.user.UserRepository;
import com.example.smartboarding.user.UserRole;
import com.example.smartboarding.user.UserStatus;
import com.example.smartboarding.payment.PaymentStatus;

import org.bson.types.ObjectId;
import org.springframework.dao.DuplicateKeyException;

@Service
public class AuthService {
	private final UserRepository userRepository;
	private final OwnerProfileRepository ownerProfileRepository;
	private final PropertyService propertyService;
	private final PasswordEncoder passwordEncoder;
	private final AuthenticationManager authenticationManager;
	private final JwtService jwtService;
	private final OtpService otpService;
	private final RefreshTokenService refreshTokenService;
	private final RevokedAccessTokenRepository revokedAccessTokenRepository;
	private final AuditService auditService;

	public AuthService(
			UserRepository userRepository,
			OwnerProfileRepository ownerProfileRepository,
			PropertyService propertyService,
			PasswordEncoder passwordEncoder,
			AuthenticationManager authenticationManager,
			JwtService jwtService,
			OtpService otpService,
			RefreshTokenService refreshTokenService,
			RevokedAccessTokenRepository revokedAccessTokenRepository,
			AuditService auditService) {
		this.userRepository = userRepository;
		this.ownerProfileRepository = ownerProfileRepository;
		this.propertyService = propertyService;
		this.passwordEncoder = passwordEncoder;
		this.authenticationManager = authenticationManager;
		this.jwtService = jwtService;
		this.otpService = otpService;
		this.refreshTokenService = refreshTokenService;
		this.revokedAccessTokenRepository = revokedAccessTokenRepository;
		this.auditService = auditService;
	}

	public RegistrationResponse registerStudent(StudentRegistrationRequest request) {
		var user = createUser(
				request.fullName(),
				request.email(),
				request.password(),
				request.phone(),
				UserRole.STUDENT,
				parseGender(request.gender()));
		user.setUsername(cleanOptional(request.username()) == null
				? user.getEmail().substring(0, user.getEmail().indexOf('@'))
				: request.username().trim());
		user.setDateOfBirth(request.dateOfBirth());
		user.setStudentId(request.studentId().trim());
		user.setUniversityName(request.university().trim());
		user.setFaculty(request.faculty().trim());
		user.setDegreeProgram(request.degree().trim());
		user.setAcademicYear(request.academicYear().trim());
		user.setSemester(cleanOptional(request.semester()));
		user.setCurrentAddress(cleanOptional(request.currentAddress()));
		user.setEmergencyContactName(cleanOptional(request.emergencyContactName()));
		user.setEmergencyContactPhone(cleanOptional(request.emergencyContactPhone()));
		try {
			user = userRepository.save(user);
		} catch (DuplicateKeyException exception) {
			throw new EmailAlreadyRegisteredException();
		} catch (RuntimeException exception) {
			if (user.getId() != null) {
				userRepository.deleteById(user.getId());
			}
			throw exception;
		}
		auditService.recordAuthenticationEvent(user, "USER_REGISTERED", "Student account registered.");
		otpService.sendEmailVerification(user.getEmail());
		return new RegistrationResponse(UserResponse.from(user));
	}

	public RegistrationResponse registerOwner(OwnerRegistrationRequest request) {
		var normalizedNic = request.nic().trim().toUpperCase(Locale.ROOT);
		if (ownerProfileRepository.existsByNicNumberIgnoreCase(normalizedNic)) {
			throw new OwnerAlreadyRegisteredException();
		}
		var propertyAddress = PropertyArea.formatAddress(
				request.buildingNumber(), request.streetName(), request.area());
		var user = createUser(
				request.fullName(),
				request.email(),
				request.password(),
				request.phone(),
				UserRole.OWNER,
				null);
		var owner = new OwnerProfile();
		owner.setFullName(user.getFullName());
		owner.setEmail(user.getEmail());
		owner.setPhone(user.getPhone());
		owner.setProfileImageUrl(user.getProfileImageUrl());
		owner.setNicNumber(normalizedNic);
		owner.setAddress(request.address().trim());
		owner.setRegistrationPropertyName(cleanOptional(request.propertyName()));
		owner.setRegistrationPropertyType(cleanOptional(request.propertyType()));
		owner.setRegistrationPropertyGender(cleanOptional(request.accommodationGender()));
		owner.setRegistrationPropertyAddress(propertyAddress);
		owner.setRegistrationPropertyBuildingNumber(request.buildingNumber().trim());
		owner.setRegistrationPropertyStreetName(request.streetName().trim());
		owner.setRegistrationPropertyArea(request.area());
		owner.setRegistrationPropertyLatitude(request.latitude());
		owner.setRegistrationPropertyLongitude(request.longitude());
		owner.setVerificationStatus(OwnerVerificationStatus.PENDING);
		user.setPaymentStatus(PaymentStatus.PENDING);
		owner.setCreatedAt(Instant.now());
		owner.setUpdatedAt(Instant.now());
		try {
			user = userRepository.save(user);
		} catch (DuplicateKeyException exception) {
			throw new EmailAlreadyRegisteredException();
		}
		owner.setUserId(new ObjectId(user.getId()));
		try {
			ownerProfileRepository.save(owner);
		} catch (DuplicateKeyException exception) {
			userRepository.deleteById(user.getId());
			throw new OwnerAlreadyRegisteredException();
		} catch (RuntimeException exception) {
			userRepository.deleteById(user.getId());
			throw exception;
		}
		try {
			propertyService.createProperty(
					new PropertyCreateRequest(
							null, null, request.propertyDescription(), null, null,
							null, null, null, null,
							null, request.distanceDisplay(), request.latitude(), request.longitude(),
							List.of(), List.of(), List.of(), request.area(),
							request.buildingNumber(), request.streetName()),
					new UserPrincipal(user));
		} catch (RuntimeException exception) {
			ownerProfileRepository.delete(owner);
			userRepository.deleteById(user.getId());
			throw exception;
		}
		auditService.recordAuthenticationEvent(user, "USER_REGISTERED", "Owner account registered.");
		otpService.sendEmailVerification(user.getEmail());
		return new RegistrationResponse(UserResponse.from(user));
	}

	public AuthSessionResponse login(LoginRequest request) {
		var normalizedEmail = normalizeEmail(request.email());
		userRepository.findByEmailIgnoreCase(normalizedEmail).ifPresent(user -> {
			if (user.getRole() == UserRole.STUDENT && user.isEmailVerified()
					&& user.getStatus() == UserStatus.PENDING_PAYMENT
					&& passwordEncoder.matches(request.password(), user.getPassword())) {
				user.setStatus(UserStatus.ACTIVE);
				user.setPaymentStatus(null);
				user.setUpdatedAt(Instant.now());
				userRepository.save(user);
			}
		});
		try {
			var authentication = authenticationManager.authenticate(
					new UsernamePasswordAuthenticationToken(normalizedEmail, request.password()));
			var principal = (UserPrincipal) authentication.getPrincipal();
			var user = principal.getUser();
			auditService.recordAuthenticationEvent(user, "LOGIN_SUCCESS", "Successful login.");
			return createSession(user);
		} catch (AuthenticationException exception) {
			auditService.recordAuthenticationEvent(null, "LOGIN_FAILED", "Authentication attempt failed.");
			throw exception;
		}
	}

	public EmailVerificationResponse verifyEmail(VerifyOtpRequest request) {
		var email = normalizeEmail(request.email());
		otpService.verify(email, OtpPurpose.EMAIL_VERIFICATION, request.otp());
		var user = userRepository.findByEmailIgnoreCase(email).orElseThrow(InvalidOtpException::new);
		if (user.getStatus() != UserStatus.PENDING_VERIFICATION) {
			throw new InvalidOtpException();
		}
		var now = Instant.now();
		user.setEmailVerified(true);
		user.setEmailVerifiedAt(now);
		var paymentRequired = user.getRole() == UserRole.OWNER
				&& user.getPaymentStatus() != PaymentStatus.PAID;
		if (user.getRole() == UserRole.STUDENT) {
			user.setPaymentStatus(null);
		}
		user.setStatus(paymentRequired ? UserStatus.PENDING_PAYMENT : UserStatus.ACTIVE);
		user.setUpdatedAt(now);
		userRepository.save(user);
		otpService.consume(email, OtpPurpose.EMAIL_VERIFICATION);
		auditService.recordAuthenticationEvent(user, "EMAIL_VERIFIED", "Email address verified.");
		return paymentRequired
				? new EmailVerificationResponse(null, true)
				: new EmailVerificationResponse(createSession(user), false);
	}

	private static String cleanOptional(String value) {
		return value == null || value.isBlank() ? null : value.trim();
	}

	public AuthSessionResponse refresh(String rawRefreshToken) {
		return createSession(refreshTokenService.consume(rawRefreshToken));
	}

	public void resetPassword(ResetPasswordRequest request) {
		if (request.newPassword().getBytes(StandardCharsets.UTF_8).length > 72) {
			throw new IllegalArgumentException("Password exceeds the supported length.");
		}
		var email = normalizeEmail(request.email());
		otpService.verify(email, OtpPurpose.PASSWORD_RESET, request.otp());
		var user = userRepository.findByEmailIgnoreCase(email).orElseThrow(InvalidOtpException::new);
		if (user.getStatus() != UserStatus.ACTIVE || !user.isEmailVerified()) {
			throw new InvalidOtpException();
		}
		user.setPassword(passwordEncoder.encode(request.newPassword()));
		user.setUpdatedAt(Instant.now());
		userRepository.save(user);
		refreshTokenService.revokeAll(user.getId());
		otpService.consume(email, OtpPurpose.PASSWORD_RESET);
		auditService.recordAuthenticationEvent(user, "PASSWORD_RESET", "Password reset completed.");
	}

	public void logout(String authorizationHeader, String rawRefreshToken, UserPrincipal principal) {
		if (authorizationHeader == null || !authorizationHeader.startsWith("Bearer ")) {
			throw new IllegalArgumentException("A bearer access token is required.");
		}
		var claims = jwtService.parseClaims(authorizationHeader.substring(7).trim());
		if (!principal.getUsername().equals(claims.getSubject()) || claims.getId() == null) {
			throw new IllegalArgumentException("Invalid access token.");
		}
		var revokedToken = new RevokedAccessToken();
		revokedToken.setId(claims.getId());
		revokedToken.setExpiresAt(claims.getExpiration().toInstant());
		revokedAccessTokenRepository.save(revokedToken);
		refreshTokenService.revoke(rawRefreshToken, principal.getUser().getId());
		auditService.recordAuthenticationEvent(principal.getUser(), "LOGOUT", "Session logged out.");
	}

	public void resendEmailVerification(EmailRequest request) {
		otpService.resendEmailVerification(request.email());
	}

	public void requestPasswordReset(EmailRequest request) {
		otpService.requestPasswordReset(request.email());
	}

	private AuthSessionResponse createSession(User user) {
		return new AuthSessionResponse(
				jwtService.generateAccessToken(user),
				refreshTokenService.issue(user),
				UserResponse.from(user));
	}

	private User createUser(
			String fullName,
			String email,
			String rawPassword,
			String phone,
			UserRole role,
			UserGender gender) {
		var normalizedEmail = normalizeEmail(email);
		if (rawPassword.getBytes(StandardCharsets.UTF_8).length > 72) {
			throw new IllegalArgumentException("Password exceeds the supported length.");
		}
		if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
			throw new EmailAlreadyRegisteredException();
		}

		var now = Instant.now();
		var user = new User();
		user.setFullName(fullName.trim());
		user.setEmail(normalizedEmail);
		user.setPassword(passwordEncoder.encode(rawPassword));
		user.setPhone(phone.trim());
		user.setRole(role);
		user.setGender(gender);
		user.setStatus(UserStatus.PENDING_VERIFICATION);
		user.setEmailVerified(false);
		user.setCreatedAt(now);
		user.setUpdatedAt(now);

		return user;
	}

	private static String normalizeEmail(String email) {
		return email.trim().toLowerCase(Locale.ROOT);
	}

	private static UserGender parseGender(String gender) {
		if (gender == null || gender.isBlank()) {
			return null;
		}
		try {
			return UserGender.valueOf(gender.trim().toUpperCase(Locale.ROOT));
		} catch (IllegalArgumentException exception) {
			throw new IllegalArgumentException("Gender must be Male or Female.");
		}
	}
}
