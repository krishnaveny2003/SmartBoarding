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
		String status,
		String suspensionReason,
		Instant suspendedAt,
		Instant suspensionUntil,
		Instant complaintWarningAt,
		String complaintWarningReason,
		String complaintWarningExplanation) {

	public AdminOwnerResponse(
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
		this(id, name, email, avatar, phone, city, nic, electricityAccount,
				verificationStatus, registeredAt, status, null, null, null, null, null, null);
	}
}
