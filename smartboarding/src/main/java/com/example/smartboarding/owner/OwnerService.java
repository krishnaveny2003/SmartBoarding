package com.example.smartboarding.owner;

import org.bson.types.ObjectId;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import com.example.smartboarding.security.UserPrincipal;
import com.example.smartboarding.user.UserNotFoundException;
import com.example.smartboarding.user.UserRole;
import com.example.smartboarding.user.UserService;
import com.example.smartboarding.user.dto.ProfileUpdateRequest;
import com.example.smartboarding.user.dto.UserProfileResponse;

@Service
public class OwnerService {
	private final OwnerProfileRepository ownerProfileRepository;
	private final UserService userService;

	public OwnerService(OwnerProfileRepository ownerProfileRepository, UserService userService) {
		this.ownerProfileRepository = ownerProfileRepository;
		this.userService = userService;
	}

	public UserProfileResponse getProfile(UserPrincipal principal) {
		var ownerId = requireOwner(principal);
		requireOwnerProfile(ownerId);
		return userService.getProfile(ownerId.toHexString());
	}

	public UserProfileResponse updateProfile(UserPrincipal principal, ProfileUpdateRequest request) {
		var ownerId = requireOwner(principal);
		requireOwnerProfile(ownerId);
		return userService.updateProfile(ownerId.toHexString(), request);
	}

	private ObjectId requireOwner(UserPrincipal principal) {
		if (principal.getRole() != UserRole.OWNER) {
			throw new AccessDeniedException("Only house owners can access owner profile operations.");
		}
		return new ObjectId(principal.getUser().getId());
	}

	private void requireOwnerProfile(ObjectId ownerId) {
		ownerProfileRepository.findByUserId(ownerId).orElseThrow(UserNotFoundException::new);
	}
}
