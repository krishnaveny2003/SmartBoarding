package com.example.smartboarding.admin;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.data.mongodb.core.MongoTemplate;

import com.example.smartboarding.admin.dto.AdminStatusRequest;
import com.example.smartboarding.audit.AuditService;
import com.example.smartboarding.owner.OwnerProfileRepository;
import com.example.smartboarding.security.UserPrincipal;
import com.example.smartboarding.user.User;
import com.example.smartboarding.user.UserRepository;
import com.example.smartboarding.user.UserRole;
import com.example.smartboarding.user.UserStatus;

@ExtendWith(MockitoExtension.class)
class AdminServiceTests {
	@Mock
	private UserRepository userRepository;

	@Mock
	private OwnerProfileRepository ownerProfileRepository;

	@Mock
	private MongoTemplate mongoTemplate;

	@Mock
	private AuditService auditService;

	@Test
	void requiresReasonToSuspendAccount() {
		var target = user("507f1f77bcf86cd799439011", UserRole.STUDENT, UserStatus.ACTIVE, true);
		var admin = user("507f1f77bcf86cd799439012", UserRole.ADMIN, UserStatus.ACTIVE, true);
		when(userRepository.findById(target.getId())).thenReturn(Optional.of(target));

		assertThrows(IllegalArgumentException.class, () -> service().changeStatus(
				target.getId(), new AdminStatusRequest("Suspended", " "), new UserPrincipal(admin), UserRole.STUDENT));

		verify(userRepository, never()).save(target);
		verify(auditService, never()).recordAdminAction(
				org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
				org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.anyString(),
				org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
				org.mockito.ArgumentMatchers.any());
	}

	@Test
	void preventsAdministratorFromChangingOwnAccountStatus() {
		var admin = user("507f1f77bcf86cd799439012", UserRole.ADMIN, UserStatus.ACTIVE, true);
		when(userRepository.findById(admin.getId())).thenReturn(Optional.of(admin));

		assertThrows(AccessDeniedException.class, () -> service().changeStatus(
				admin.getId(), new AdminStatusRequest("Suspended", "test"), new UserPrincipal(admin), null));

		verify(userRepository, never()).save(admin);
	}

	@Test
	void doesNotActivateAnUnverifiedAccount() {
		var target = user("507f1f77bcf86cd799439011", UserRole.STUDENT, UserStatus.PENDING_VERIFICATION, false);
		var admin = user("507f1f77bcf86cd799439012", UserRole.ADMIN, UserStatus.ACTIVE, true);
		when(userRepository.findById(target.getId())).thenReturn(Optional.of(target));

		assertThrows(IllegalArgumentException.class, () -> service().changeStatus(
				target.getId(), new AdminStatusRequest("Active", null), new UserPrincipal(admin), UserRole.STUDENT));

		verify(userRepository, never()).save(target);
	}

	@Test
	void suspendsOwnerWithReasonAndTemporaryDuration() {
		var target = user("507f1f77bcf86cd799439011", UserRole.OWNER, UserStatus.ACTIVE, true);
		var admin = user("507f1f77bcf86cd799439012", UserRole.ADMIN, UserStatus.ACTIVE, true);
		when(userRepository.findById(target.getId())).thenReturn(Optional.of(target));
		when(userRepository.save(target)).thenReturn(target);

		service().changeStatus(
				target.getId(),
				new AdminStatusRequest("Suspended", "Repeated verified complaint violations", 30),
				new UserPrincipal(admin),
				UserRole.OWNER);

		assertNotNull(target.getSuspensionUntil());
		assertNotNull(target.getSuspendedAt());
		org.junit.jupiter.api.Assertions.assertEquals(
				"Repeated verified complaint violations", target.getSuspensionReason());
		verify(userRepository).save(target);
	}

	@Test
	void rejectsInvalidSuspensionDuration() {
		var target = user("507f1f77bcf86cd799439011", UserRole.OWNER, UserStatus.ACTIVE, true);
		var admin = user("507f1f77bcf86cd799439012", UserRole.ADMIN, UserStatus.ACTIVE, true);
		when(userRepository.findById(target.getId())).thenReturn(Optional.of(target));

		assertThrows(IllegalArgumentException.class, () -> service().changeStatus(
				target.getId(),
				new AdminStatusRequest("Suspended", "Repeated verified complaint violations", 0),
				new UserPrincipal(admin),
				UserRole.OWNER));

		verify(userRepository, never()).save(target);
	}

	private AdminService service() {
		return new AdminService(
				userRepository, ownerProfileRepository, mongoTemplate, auditService);
	}

	private static User user(String id, UserRole role, UserStatus status, boolean verified) {
		var user = new User();
		user.setId(id);
		user.setFullName("Test User");
		user.setEmail("user@example.test");
		user.setRole(role);
		user.setStatus(status);
		user.setEmailVerified(verified);
		return user;
	}
}
