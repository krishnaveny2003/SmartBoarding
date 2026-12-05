package com.example.smartboarding.admin.dto;

import java.time.Instant;

import com.example.smartboarding.user.UserRole;
import com.example.smartboarding.user.UserStatus;

public record AdminRecentRegistration(
		String id,
		String name,
		UserRole role,
		UserStatus status,
		boolean emailVerified,
		Instant registeredAt) {
}
