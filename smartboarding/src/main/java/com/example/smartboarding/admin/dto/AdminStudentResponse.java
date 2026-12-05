package com.example.smartboarding.admin.dto;

import java.time.Instant;

public record AdminStudentResponse(
		String id,
		String name,
		String email,
		String avatar,
		String university,
		String degree,
		String studentId,
		String phone,
		String nic,
		Instant registeredAt,
		String status) {
}
