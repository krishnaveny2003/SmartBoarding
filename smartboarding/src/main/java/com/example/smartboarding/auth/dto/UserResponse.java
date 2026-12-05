package com.example.smartboarding.auth.dto;

import com.example.smartboarding.user.User;
import com.example.smartboarding.user.UserGender;
import com.example.smartboarding.user.UserRole;
import com.example.smartboarding.user.UserStatus;

public record UserResponse(
		String id,
		String fullName,
		String email,
		String phone,
		UserRole role,
		UserStatus status,
		boolean emailVerified,
		String profileImageUrl,
		UserGender gender,
		String studentId,
		String universityName,
		String degreeProgram) {

	public static UserResponse from(User user) {
		return new UserResponse(
				user.getId(),
				user.getFullName(),
				user.getEmail(),
				user.getPhone(),
				user.getRole(),
				user.getStatus(),
				user.isEmailVerified(),
				user.getProfileImageUrl(),
				user.getGender(),
				user.getStudentId(),
				user.getUniversityName(),
				user.getDegreeProgram());
	}
}
