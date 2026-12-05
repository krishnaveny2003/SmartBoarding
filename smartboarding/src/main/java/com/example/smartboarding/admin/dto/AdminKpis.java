package com.example.smartboarding.admin.dto;

import java.math.BigDecimal;

public record AdminKpis(
		long totalRegisteredUsers,
		long totalStudents,
		long totalOwners,
		long totalProperties,
		long verifiedProperties,
		long pendingVerifications,
		long totalBookings,
		BigDecimal totalRevenueLKR,
		long activeUsers,
		long suspendedUsers,
		long pendingVerificationUsers) {
}
