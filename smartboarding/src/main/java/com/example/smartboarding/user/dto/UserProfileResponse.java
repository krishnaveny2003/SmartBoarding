package com.example.smartboarding.user.dto;

import com.example.smartboarding.auth.dto.UserResponse;

public record UserProfileResponse(
		UserResponse user,
		StudentProfileData student,
		OwnerProfileData owner) {
}
