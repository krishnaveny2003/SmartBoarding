package com.example.smartboarding.user;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.bson.types.ObjectId;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.example.smartboarding.owner.OwnerProfileRepository;
import com.example.smartboarding.owner.OwnerProfile;
import com.example.smartboarding.user.dto.ProfileUpdateRequest;

@ExtendWith(MockitoExtension.class)
class UserServiceTests {
	private static final String STUDENT_ID = "507f1f77bcf86cd799439011";

	@Mock
	private UserRepository userRepository;

	@Mock
	private OwnerProfileRepository ownerProfileRepository;

	@InjectMocks
	private UserService userService;

	@Test
	void updatesStudentProfileWithoutChangingEmailOrRole() {
		var user = new User();
		user.setId(STUDENT_ID);
		user.setFullName("Original Name");
		user.setEmail("student@example.test");
		user.setPhone("+94771234567");
		user.setRole(UserRole.STUDENT);
		user.setCurrentAddress("Old address");

		when(userRepository.findById(STUDENT_ID)).thenReturn(Optional.of(user));
		userService.updateProfile(STUDENT_ID, new ProfileUpdateRequest(
				" Updated Name ",
				"+94779876543",
				null,
				" New address ",
				" Emergency Contact ",
				"+94770001122",
				null));

		assertEquals("Updated Name", user.getFullName());
		assertEquals("+94779876543", user.getPhone());
		assertEquals("student@example.test", user.getEmail());
		assertEquals(UserRole.STUDENT, user.getRole());
		assertEquals("New address", user.getCurrentAddress());
		assertEquals("Emergency Contact", user.getEmergencyContactName());
		assertEquals("+94770001122", user.getEmergencyContactPhone());
		verify(userRepository).save(user);
	}

	@Test
	void updatesOwnerContactDetailsInUsersAndOwnersCollections() {
		var owner = new User();
		owner.setId(STUDENT_ID);
		owner.setFullName("Original Owner");
		owner.setEmail("owner@example.test");
		owner.setPhone("+94771234567");
		owner.setRole(UserRole.OWNER);
		var profile = new OwnerProfile();
		when(userRepository.findById(STUDENT_ID)).thenReturn(Optional.of(owner));
		when(ownerProfileRepository.findByUserId(new ObjectId(STUDENT_ID))).thenReturn(Optional.of(profile));

		userService.updateProfile(STUDENT_ID, new ProfileUpdateRequest(
				"Updated Owner",
				"+94779876543",
				"https://example.test/owner.png",
				null,
				null,
				null,
				"New owner address"));

		assertEquals("Updated Owner", profile.getFullName());
		assertEquals("+94779876543", profile.getPhone());
		assertEquals("https://example.test/owner.png", profile.getProfileImageUrl());
		assertEquals("New owner address", profile.getAddress());
		verify(ownerProfileRepository).save(profile);
	}
}
