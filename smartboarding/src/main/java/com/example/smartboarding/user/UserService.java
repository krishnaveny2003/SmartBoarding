package com.example.smartboarding.user;

import java.time.Instant;

import org.bson.types.ObjectId;
import org.springframework.stereotype.Service;

import com.example.smartboarding.auth.dto.UserResponse;
import com.example.smartboarding.owner.OwnerProfileRepository;
import com.example.smartboarding.user.dto.OwnerProfileData;
import com.example.smartboarding.user.dto.ProfileUpdateRequest;
import com.example.smartboarding.user.dto.StudentProfileData;
import com.example.smartboarding.user.dto.UserProfileResponse;

@Service
public class UserService {
	private final UserRepository userRepository;
	private final OwnerProfileRepository ownerProfileRepository;

	public UserService(
			UserRepository userRepository,
			OwnerProfileRepository ownerProfileRepository) {
		this.userRepository = userRepository;
		this.ownerProfileRepository = ownerProfileRepository;
	}

	public UserProfileResponse getProfile(String userId) {
		var user = findUser(userId);
		var student = user.getRole() == UserRole.STUDENT
				? StudentProfileData.from(user)
				: null;
		var owner = user.getRole() == UserRole.OWNER
				? ownerProfileRepository.findByUserId(new ObjectId(userId))
						.map(OwnerProfileData::from).orElse(null)
				: null;
		return new UserProfileResponse(UserResponse.from(user), student, owner);
	}

	public UserProfileResponse updateProfile(String userId, ProfileUpdateRequest request) {
		var user = findUser(userId);
		if (request.fullName() != null) {
			var fullName = request.fullName().trim();
			if (fullName.length() < 2) {
				throw new IllegalArgumentException("Full name must contain at least two characters.");
			}
			user.setFullName(fullName);
		}
		if (request.phone() != null) {
			user.setPhone(request.phone().trim());
		}
		if (request.profileImageUrl() != null) {
			user.setProfileImageUrl(request.profileImageUrl().isBlank() ? null : request.profileImageUrl().trim());
		}
		if (user.getRole() == UserRole.STUDENT) {
			if (request.gender() != null) user.setGender(request.gender());
			if (request.universityName() != null) user.setUniversityName(request.universityName().trim());
			if (request.faculty() != null) user.setFaculty(request.faculty().trim());
			if (request.degreeProgram() != null) user.setDegreeProgram(request.degreeProgram().trim());
			if (request.academicYear() != null) user.setAcademicYear(request.academicYear().trim());
			if (request.semester() != null) user.setSemester(request.semester().trim());
			if (request.district() != null) user.setDistrict(request.district().trim());
			if (request.city() != null) user.setCity(request.city().trim());
			if (request.currentAddress() != null) user.setCurrentAddress(request.currentAddress().trim());
			if (request.emergencyContactName() != null) {
				user.setEmergencyContactName(request.emergencyContactName().trim());
			}
			if (request.emergencyContactPhone() != null) {
				user.setEmergencyContactPhone(request.emergencyContactPhone().trim());
			}
		}
		user.setUpdatedAt(Instant.now());
		userRepository.save(user);

		var objectId = new ObjectId(userId);
		if (user.getRole() == UserRole.OWNER) {
			ownerProfileRepository.findByUserId(objectId).ifPresent(profile -> {
				if (request.fullName() != null) profile.setFullName(user.getFullName());
				if (request.phone() != null) profile.setPhone(user.getPhone());
				if (request.profileImageUrl() != null) profile.setProfileImageUrl(user.getProfileImageUrl());
				if (request.address() != null) profile.setAddress(request.address().trim());
				profile.setUpdatedAt(Instant.now());
				ownerProfileRepository.save(profile);
			});
		}
		return getProfile(userId);
	}

	private User findUser(String userId) {
		return userRepository.findById(userId).orElseThrow(UserNotFoundException::new);
	}
}
