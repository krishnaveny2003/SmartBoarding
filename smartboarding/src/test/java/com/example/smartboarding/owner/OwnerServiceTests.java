package com.example.smartboarding.owner;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.bson.types.ObjectId;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import com.example.smartboarding.security.UserPrincipal;
import com.example.smartboarding.user.User;
import com.example.smartboarding.user.UserRole;
import com.example.smartboarding.user.UserService;
import com.example.smartboarding.user.dto.ProfileUpdateRequest;

@ExtendWith(MockitoExtension.class)
class OwnerServiceTests {
	private static final String OWNER_ID = "507f1f77bcf86cd799439011";

	@Mock
	private OwnerProfileRepository ownerProfileRepository;

	@Mock
	private UserService userService;

	@InjectMocks
	private OwnerService ownerService;

	@Test
	void getsProfileForAuthenticatedOwnerOnly() {
		var owner = owner(OWNER_ID, UserRole.OWNER);
		when(ownerProfileRepository.findByUserId(new ObjectId(OWNER_ID)))
				.thenReturn(Optional.of(new OwnerProfile()));

		ownerService.getProfile(new UserPrincipal(owner));

		verify(userService).getProfile(OWNER_ID);
	}

	@Test
	void rejectsStudentsBeforeLoadingAnyOwnerData() {
		assertThrows(AccessDeniedException.class,
				() -> ownerService.getProfile(new UserPrincipal(owner(OWNER_ID, UserRole.STUDENT))));

		verify(ownerProfileRepository, never()).findByUserId(new ObjectId(OWNER_ID));
		verify(userService, never()).getProfile(OWNER_ID);
	}

	@Test
	void updatesOnlyTheAuthenticatedOwnersProfile() {
		var owner = owner(OWNER_ID, UserRole.OWNER);
		when(ownerProfileRepository.findByUserId(new ObjectId(OWNER_ID)))
				.thenReturn(Optional.of(new OwnerProfile()));
		var request = new ProfileUpdateRequest("Owner Name", "+94771234567", null, null, null, null, "Owner address");

		ownerService.updateProfile(new UserPrincipal(owner), request);

		verify(userService).updateProfile(OWNER_ID, request);
	}

	private static User owner(String id, UserRole role) {
		var user = new User();
		user.setId(id);
		user.setRole(role);
		return user;
	}
}
