package com.example.smartboarding.admin.dto;

import java.time.Instant;

public record AdminOwnerResponse(
		String id,
		String name,
		String email,
		String avatar,
		String phone,
		String city,
		String nic,
		String electricityAccount,
		String verificationStatus,
		Instant registeredAt,
		String status) {
}
