package com.example.smartboarding.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.example.smartboarding.audit.AuditService;
import com.example.smartboarding.auth.dto.AdminProvisioningRequest;
import com.example.smartboarding.user.User;
import com.example.smartboarding.user.UserRepository;
import com.example.smartboarding.user.UserRole;
import com.example.smartboarding.user.UserStatus;

@ExtendWith(MockitoExtension.class)
class AdminProvisioningServiceTests {
	@Mock
	private UserRepository userRepository;

	@Mock
	private PasswordEncoder passwordEncoder;

	@Mock
	private AuditService auditService;

	@Test
	void rejectsProvisioningWithoutConfiguredSecret() {
		var service = new AdminProvisioningService(userRepository, passwordEncoder, auditService, "");

		assertThrows(AccessDeniedException.class, () -> service.provision("wrong", request()));

		verify(userRepository, never()).save(any(User.class));
	}

	@Test
	void createsActiveVerifiedAdminOnlyAfterSecretMatches() {
		var service = new AdminProvisioningService(userRepository, passwordEncoder, auditService, "a".repeat(32));
		when(userRepository.existsByEmailIgnoreCase("admin@example.com")).thenReturn(false);
		when(passwordEncoder.encode("password123")).thenReturn("$2a$12$hash");
		when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
			var user = invocation.getArgument(0, User.class);
			user.setId("507f1f77bcf86cd799439011");
			return user;
		});

		var response = service.provision("a".repeat(32), request());

		assertEquals(UserRole.ADMIN, response.role());
		var savedUser = org.mockito.ArgumentCaptor.forClass(User.class);
		verify(userRepository).save(savedUser.capture());
		assertEquals(UserStatus.ACTIVE, savedUser.getValue().getStatus());
		assertEquals(true, savedUser.getValue().isEmailVerified());
		verify(auditService).recordAuthenticationEvent(
				savedUser.getValue(), "ADMIN_PROVISIONED", "Administrator account provisioned.");
	}

	private static AdminProvisioningRequest request() {
		return new AdminProvisioningRequest("Admin User", "admin@example.com", "password123", "+94771234567");
	}
}
