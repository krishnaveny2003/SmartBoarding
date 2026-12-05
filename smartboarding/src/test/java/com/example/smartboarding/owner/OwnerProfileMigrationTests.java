package com.example.smartboarding.owner;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.bson.types.ObjectId;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.example.smartboarding.user.User;
import com.example.smartboarding.user.UserRepository;
import com.example.smartboarding.user.UserRole;

@ExtendWith(MockitoExtension.class)
class OwnerProfileMigrationTests {
	@Mock
	private OwnerProfileRepository ownerProfileRepository;

	@Mock
	private UserRepository userRepository;

	@Test
	void copiesExistingOwnerDetailsIntoOwnersCollectionWithoutCopyingCredentials() {
		var userId = new ObjectId("507f1f77bcf86cd799439011");
		var user = new User();
		user.setId(userId.toHexString());
		user.setFullName("Existing Owner");
		user.setEmail("owner@example.test");
		user.setPhone("+94771234567");
		user.setProfileImageUrl("https://example.test/owner.png");
		user.setPassword("hashed-password");
		user.setRole(UserRole.OWNER);
		when(userRepository.findByRole(UserRole.OWNER)).thenReturn(List.of(user));
		when(ownerProfileRepository.findByUserId(userId)).thenReturn(Optional.empty());

		new OwnerProfileMigration(ownerProfileRepository, userRepository).run(null);

		var saved = ArgumentCaptor.forClass(OwnerProfile.class);
		verify(ownerProfileRepository).save(saved.capture());
		assertEquals(userId, saved.getValue().getUserId());
		assertEquals("Existing Owner", saved.getValue().getFullName());
		assertEquals("owner@example.test", saved.getValue().getEmail());
		assertEquals("+94771234567", saved.getValue().getPhone());
		assertEquals("https://example.test/owner.png", saved.getValue().getProfileImageUrl());
		assertEquals(OwnerVerificationStatus.PENDING, saved.getValue().getVerificationStatus());
		assertNull(saved.getValue().getNicNumber());
	}

	@Test
	void fillsOnlyMissingDetailsOnExistingOwnerProfile() {
		var userId = new ObjectId("507f1f77bcf86cd799439011");
		var user = new User();
		user.setId(userId.toHexString());
		user.setFullName("Owner Name");
		user.setEmail("owner@example.test");
		user.setPhone("+94771234567");
		user.setRole(UserRole.OWNER);
		var profile = new OwnerProfile();
		profile.setUserId(userId);
		profile.setFullName("Saved Name");
		when(userRepository.findByRole(UserRole.OWNER)).thenReturn(List.of(user));
		when(ownerProfileRepository.findByUserId(userId)).thenReturn(Optional.of(profile));

		new OwnerProfileMigration(ownerProfileRepository, userRepository).run(null);

		assertEquals("Saved Name", profile.getFullName());
		assertEquals("owner@example.test", profile.getEmail());
		assertEquals("+94771234567", profile.getPhone());
		verify(ownerProfileRepository).save(profile);
	}
}
