package com.example.smartboarding.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.example.smartboarding.auth.dto.LoginRequest;
import com.example.smartboarding.auth.dto.OwnerRegistrationRequest;
import com.example.smartboarding.auth.dto.StudentRegistrationRequest;
import com.example.smartboarding.auth.dto.VerifyOtpRequest;
import com.example.smartboarding.audit.AuditService;
import com.example.smartboarding.owner.OwnerProfile;
import com.example.smartboarding.owner.OwnerProfileRepository;
import com.example.smartboarding.property.PropertyService;
import com.example.smartboarding.property.dto.PropertyCreateRequest;
import com.example.smartboarding.security.JwtService;
import com.example.smartboarding.security.UserPrincipal;
import com.example.smartboarding.user.User;
import com.example.smartboarding.user.UserRepository;
import com.example.smartboarding.user.UserRole;
import com.example.smartboarding.user.UserStatus;
import com.example.smartboarding.payment.PaymentStatus;

@ExtendWith(MockitoExtension.class)
class AuthServiceTests {
	@Mock
	private UserRepository userRepository;

	@Mock
	private OwnerProfileRepository ownerProfileRepository;

	@Mock
	private PropertyService propertyService;

	@Mock
	private PasswordEncoder passwordEncoder;

	@Mock
	private AuthenticationManager authenticationManager;

	@Mock
	private JwtService jwtService;

	@Mock
	private OtpService otpService;

	@Mock
	private RefreshTokenService refreshTokenService;

	@Mock
	private com.example.smartboarding.security.RevokedAccessTokenRepository revokedAccessTokenRepository;

	@Mock
	private AuditService auditService;

	@InjectMocks
	private AuthService authService;

	@Test
	void studentRegistrationNormalizesEmailHashesPasswordAndForcesStudentRole() {
		when(userRepository.existsByEmailIgnoreCase("johnrem-ec22040@stu.kln.ac.lk")).thenReturn(false);
		when(passwordEncoder.encode("password123")).thenReturn("$2a$12$encoded-value");
		when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
			var user = invocation.getArgument(0, User.class);
			user.setId("507f1f77bcf86cd799439011");
			return user;
		});
		var response = authService.registerStudent(new StudentRegistrationRequest(
				"Test Student", " JohnRem-EC22040@Stu.Kln.Ac.Lk ", "password123", "+94771234567", "Female",
				"STUDENT-1", "University of Kelaniya", "Science", "BSc Computer Science", "Year 2", "Kelaniya",
				"Parent", "+94771234568"));

		var savedUser = ArgumentCaptor.forClass(User.class);
		verify(userRepository).save(savedUser.capture());
		assertEquals("johnrem-ec22040@stu.kln.ac.lk", savedUser.getValue().getEmail());
		assertEquals("$2a$12$encoded-value", savedUser.getValue().getPassword());
		assertNotEquals("password123", savedUser.getValue().getPassword());
		assertEquals(UserRole.STUDENT, savedUser.getValue().getRole());
		assertEquals(UserStatus.PENDING_VERIFICATION, savedUser.getValue().getStatus());
		assertEquals(false, savedUser.getValue().isEmailVerified());
		assertEquals(null, savedUser.getValue().getPaymentStatus());
		assertEquals("STUDENT", response.user().role().name());
		assertEquals("johnrem-ec22040@stu.kln.ac.lk", response.user().email());
		assertEquals("STUDENT-1", savedUser.getValue().getStudentId());
		assertEquals("University of Kelaniya", savedUser.getValue().getUniversityName());
		assertEquals("STUDENT-1", response.user().studentId());
		verify(otpService).sendEmailVerification("johnrem-ec22040@stu.kln.ac.lk");
		verify(auditService).recordAuthenticationEvent(any(User.class), anyString(), anyString());
	}

	@Test
	void studentEmailVerificationActivatesAccountAndIssuesAnAuthenticatedSession() {
		var user = new User();
		user.setId("507f1f77bcf86cd799439011");
		user.setEmail("student@example.com");
		user.setRole(UserRole.STUDENT);
		user.setStatus(UserStatus.PENDING_VERIFICATION);
		user.setPaymentStatus(PaymentStatus.PENDING);
		when(userRepository.findByEmailIgnoreCase("student@example.com")).thenReturn(java.util.Optional.of(user));
		when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));
		when(jwtService.generateAccessToken(user)).thenReturn("signed-access-token");
		when(refreshTokenService.issue(user)).thenReturn("refresh-token");

		var result = authService.verifyEmail(new VerifyOtpRequest("student@example.com", "123456"));

		assertEquals(false, result.paymentRequired());
		assertEquals("signed-access-token", result.session().token());
		assertEquals("refresh-token", result.session().refreshToken());
		assertEquals(UserStatus.ACTIVE, user.getStatus());
		assertEquals(true, user.isEmailVerified());
		assertEquals(null, user.getPaymentStatus());
		verify(otpService).verify("student@example.com", com.example.smartboarding.auth.OtpPurpose.EMAIL_VERIFICATION, "123456");
		verify(otpService).consume("student@example.com", com.example.smartboarding.auth.OtpPurpose.EMAIL_VERIFICATION);
		verify(refreshTokenService).issue(user);
	}

	@Test
	void ownerRegistrationCannotSelectAnotherRole() {
		when(userRepository.existsByEmailIgnoreCase("owner@example.com")).thenReturn(false);
		when(ownerProfileRepository.existsByNicNumberIgnoreCase("123456789V")).thenReturn(false);
		when(passwordEncoder.encode("password123")).thenReturn("$2a$12$encoded-value");
		when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
			var user = invocation.getArgument(0, User.class);
			user.setId("507f1f77bcf86cd799439011");
			return user;
		});
		authService.registerOwner(new OwnerRegistrationRequest(
				"Test Owner", "owner@example.com", "password123", "+94771234567", "123456789V", "Kelaniya",
				"Green View Lodge", "BOARDING_HOUSE", "Boys", "42 Main Road", "Dalugama", 6.9744, 79.9161,
				"Student accommodation near campus.", "Dalugama", "No. 42/3", "Main Road"));

		var savedUser = ArgumentCaptor.forClass(User.class);
		verify(userRepository).save(savedUser.capture());
		assertEquals(UserRole.OWNER, savedUser.getValue().getRole());
		assertEquals(PaymentStatus.PENDING, savedUser.getValue().getPaymentStatus());
		var savedOwner = ArgumentCaptor.forClass(OwnerProfile.class);
		verify(ownerProfileRepository).save(savedOwner.capture());
		assertEquals("Test Owner", savedOwner.getValue().getFullName());
		assertEquals("owner@example.com", savedOwner.getValue().getEmail());
		assertEquals("+94771234567", savedOwner.getValue().getPhone());
		assertEquals("123456789V", savedOwner.getValue().getNicNumber());
		assertEquals("507f1f77bcf86cd799439011", savedOwner.getValue().getUserId().toHexString());
		assertEquals("Green View Lodge", savedOwner.getValue().getRegistrationPropertyName());
		assertEquals("BOARDING_HOUSE", savedOwner.getValue().getRegistrationPropertyType());
		assertEquals("Boys", savedOwner.getValue().getRegistrationPropertyGender());
		assertEquals("No. 42/3, Main Road, Dalugama, Kelaniya",
				savedOwner.getValue().getRegistrationPropertyAddress());
		assertEquals("No. 42/3", savedOwner.getValue().getRegistrationPropertyBuildingNumber());
		assertEquals("Main Road", savedOwner.getValue().getRegistrationPropertyStreetName());
		assertEquals("Dalugama", savedOwner.getValue().getRegistrationPropertyArea());
		assertEquals(6.9744, savedOwner.getValue().getRegistrationPropertyLatitude());
		assertEquals(79.9161, savedOwner.getValue().getRegistrationPropertyLongitude());
		var propertyRequest = ArgumentCaptor.forClass(PropertyCreateRequest.class);
		var ownerPrincipal = ArgumentCaptor.forClass(UserPrincipal.class);
		verify(propertyService).createProperty(propertyRequest.capture(), ownerPrincipal.capture());
		assertEquals("Student accommodation near campus.", propertyRequest.getValue().description());
		assertEquals(null, propertyRequest.getValue().city());
		assertEquals(null, propertyRequest.getValue().nearestUniversity());
		assertEquals(null, propertyRequest.getValue().monthlyPrice());
		assertEquals(null, propertyRequest.getValue().depositAmount());
		assertEquals(List.of(), propertyRequest.getValue().amenities());
		assertEquals("Dalugama", propertyRequest.getValue().area());
		assertEquals("No. 42/3", propertyRequest.getValue().buildingNumber());
		assertEquals("Main Road", propertyRequest.getValue().streetName());
		assertEquals("Dalugama", propertyRequest.getValue().distanceDisplay());
		assertEquals("507f1f77bcf86cd799439011", ownerPrincipal.getValue().getUser().getId());
		verify(otpService).sendEmailVerification("owner@example.com");
	}

	@Test
	void ownerEmailVerificationRequiresRegistrationPaymentBeforeIssuingASession() {
		var user = new User();
		user.setId("507f1f77bcf86cd799439011");
		user.setEmail("owner@example.com");
		user.setRole(UserRole.OWNER);
		user.setStatus(UserStatus.PENDING_VERIFICATION);
		user.setPaymentStatus(PaymentStatus.PENDING);
		when(userRepository.findByEmailIgnoreCase("owner@example.com")).thenReturn(java.util.Optional.of(user));
		when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

		var result = authService.verifyEmail(new VerifyOtpRequest("owner@example.com", "123456"));

		assertEquals(true, result.paymentRequired());
		assertEquals(null, result.session());
		assertEquals(UserStatus.PENDING_PAYMENT, user.getStatus());
		assertEquals(true, user.isEmailVerified());
		verify(refreshTokenService, never()).issue(any(User.class));
	}

	@Test
	void duplicateOwnerIdentityIsRejected() {
		when(ownerProfileRepository.existsByNicNumberIgnoreCase("123456789V")).thenReturn(true);

		assertThrows(OwnerAlreadyRegisteredException.class, () -> authService.registerOwner(
				new OwnerRegistrationRequest(
						"Test Owner", "owner@example.com", "password123", "+94771234567", "123456789V", "Kelaniya",
						null, null, null, null, null, null, null, null)));
	}

	@Test
	void duplicateEmailIsRejectedBeforePasswordHashing() {
		when(userRepository.existsByEmailIgnoreCase("johnrem-ec22040@stu.kln.ac.lk")).thenReturn(true);

		assertThrows(EmailAlreadyRegisteredException.class, () -> authService.registerStudent(
				new StudentRegistrationRequest(
						"Test Student", "johnrem-ec22040@stu.kln.ac.lk", "password123", "+94771234567", "Male",
						"STUDENT-1", "University of Kelaniya", "Science", "BSc Computer Science", "Year 2",
						"Kelaniya", "Parent", "+94771234568")));
	}

	@Test
	void loginReturnsSignedTokenAndPublicUser() {
		var user = new User();
		user.setId("507f1f77bcf86cd799439011");
		user.setFullName("Test Student");
		user.setEmail("student@example.com");
		user.setPassword("$2a$12$encoded-value");
		user.setPhone("+94771234567");
		user.setRole(UserRole.STUDENT);
		user.setStatus(UserStatus.ACTIVE);
		user.setEmailVerified(true);
		var principal = new UserPrincipal(user);
		var authentication = UsernamePasswordAuthenticationToken.authenticated(
				principal, null, principal.getAuthorities());
		when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
				.thenReturn(authentication);
		when(jwtService.generateAccessToken(user)).thenReturn("signed-access-token");
		when(refreshTokenService.issue(user)).thenReturn("refresh-token");

		var response = authService.login(new LoginRequest("STUDENT@example.com", "password123"));

		assertEquals("signed-access-token", response.token());
		assertEquals("refresh-token", response.refreshToken());
		assertEquals("student@example.com", response.user().email());
		assertEquals(UserRole.STUDENT, response.user().role());
	}

	@Test
	void loginActivatesPreviouslyVerifiedStudentWithoutRegistrationPayment() {
		var user = new User();
		user.setId("507f1f77bcf86cd799439011");
		user.setFullName("Test Student");
		user.setEmail("student@example.com");
		user.setPassword("encoded-password");
		user.setRole(UserRole.STUDENT);
		user.setStatus(UserStatus.PENDING_PAYMENT);
		user.setEmailVerified(true);
		user.setPaymentStatus(PaymentStatus.PENDING);
		var principal = new UserPrincipal(user);
		var authentication = UsernamePasswordAuthenticationToken.authenticated(
				principal, null, principal.getAuthorities());
		when(userRepository.findByEmailIgnoreCase("student@example.com")).thenReturn(java.util.Optional.of(user));
		when(passwordEncoder.matches("password123", "encoded-password")).thenReturn(true);
		when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
				.thenReturn(authentication);
		when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));
		when(jwtService.generateAccessToken(user)).thenReturn("signed-access-token");
		when(refreshTokenService.issue(user)).thenReturn("refresh-token");

		var response = authService.login(new LoginRequest("student@example.com", "password123"));

		assertEquals(UserStatus.ACTIVE, user.getStatus());
		assertEquals(null, user.getPaymentStatus());
		assertEquals(true, principal.isEnabled());
		assertEquals("signed-access-token", response.token());
		assertEquals(UserStatus.ACTIVE, response.user().status());
		verify(userRepository).save(user);
	}
}
