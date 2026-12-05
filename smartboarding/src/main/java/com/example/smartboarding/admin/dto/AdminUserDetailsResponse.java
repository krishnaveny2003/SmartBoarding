package com.example.smartboarding.admin.dto;

import java.time.Instant;

import com.example.smartboarding.user.UserRole;
import com.example.smartboarding.user.UserStatus;

public record AdminUserDetailsResponse(
		String id,
		String name,
		String email,
		String phone,
		UserRole role,
		UserStatus status,
		boolean emailVerified,
		String avatar,
		Instant registeredAt,
		String studentId,
		String university,
		String degree,
		String maskedNic) {
}
