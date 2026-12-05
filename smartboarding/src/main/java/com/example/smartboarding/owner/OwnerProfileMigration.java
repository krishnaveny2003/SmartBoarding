package com.example.smartboarding.owner;

import java.time.Instant;

import org.bson.types.ObjectId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import com.example.smartboarding.user.User;
import com.example.smartboarding.user.UserRepository;
import com.example.smartboarding.user.UserRole;

@Component
public class OwnerProfileMigration implements ApplicationRunner {
	private static final Logger LOGGER = LoggerFactory.getLogger(OwnerProfileMigration.class);

	private final OwnerProfileRepository ownerProfileRepository;
	private final UserRepository userRepository;

	public OwnerProfileMigration(
			OwnerProfileRepository ownerProfileRepository,
			UserRepository userRepository) {
		this.ownerProfileRepository = ownerProfileRepository;
		this.userRepository = userRepository;
	}

	@Override
	public void run(ApplicationArguments args) {
		var migrated = 0;
		for (var user : userRepository.findByRole(UserRole.OWNER)) {
			if (user.getId() == null || !ObjectId.isValid(user.getId())) {
				LOGGER.warn("Skipping owner user record with an invalid ID.");
				continue;
			}
			var userId = new ObjectId(user.getId());
			var existing = ownerProfileRepository.findByUserId(userId);
			var profile = existing.orElseGet(() -> newProfile(user, userId));
			if (copyMissingOwnerDetails(user, profile) || existing.isEmpty()) {
				profile.setUpdatedAt(Instant.now());
				ownerProfileRepository.save(profile);
				migrated++;
			}
		}
		if (migrated > 0) {
			LOGGER.info("Migrated owner details into {} owner records.", migrated);
		}
	}

	private static OwnerProfile newProfile(User user, ObjectId userId) {
		var profile = new OwnerProfile();
		profile.setUserId(userId);
		profile.setVerificationStatus(OwnerVerificationStatus.PENDING);
		profile.setCreatedAt(user.getCreatedAt() == null ? Instant.now() : user.getCreatedAt());
		return profile;
	}

	private static boolean copyMissingOwnerDetails(User user, OwnerProfile profile) {
		var changed = false;
		if (isBlank(profile.getFullName()) && hasText(user.getFullName())) {
			profile.setFullName(user.getFullName());
			changed = true;
		}
		if (isBlank(profile.getEmail()) && hasText(user.getEmail())) {
			profile.setEmail(user.getEmail());
			changed = true;
		}
		if (isBlank(profile.getPhone()) && hasText(user.getPhone())) {
			profile.setPhone(user.getPhone());
			changed = true;
		}
		if (isBlank(profile.getProfileImageUrl()) && hasText(user.getProfileImageUrl())) {
			profile.setProfileImageUrl(user.getProfileImageUrl());
			changed = true;
		}
		return changed;
	}

	private static boolean isBlank(String value) {
		return value == null || value.isBlank();
	}

	private static boolean hasText(String value) {
		return value != null && !value.isBlank();
	}
}
