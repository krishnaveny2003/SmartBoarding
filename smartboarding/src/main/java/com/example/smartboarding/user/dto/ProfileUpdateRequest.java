package com.example.smartboarding.user.dto;

import com.example.smartboarding.user.UserGender;

import com.example.smartboarding.common.validation.SriLankanMobileNumber;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ProfileUpdateRequest(
		@Size(min = 2, max = 100) @Pattern(regexp = ".*\\S.*") String fullName,
		@SriLankanMobileNumber String phone,
		@Size(max = 500) String profileImageUrl,
		@Size(max = 500) String currentAddress,
		@Size(max = 100) String emergencyContactName,
		@SriLankanMobileNumber(allowBlank = true) String emergencyContactPhone,
		@Size(max = 300) String address,
		UserGender gender,
		@Size(max = 160) String universityName,
		@Size(max = 160) String faculty,
		@Size(max = 160) String degreeProgram,
		@Size(max = 64) String academicYear,
		@Size(max = 64) String semester,
		@Size(max = 120) String district,
		@Size(max = 120) String city) {

	public ProfileUpdateRequest(
			String fullName,
			String phone,
			String profileImageUrl,
			String currentAddress,
			String emergencyContactName,
			String emergencyContactPhone,
			String address) {
		this(fullName, phone, profileImageUrl, currentAddress, emergencyContactName,
				emergencyContactPhone, address, null, null, null, null, null, null, null, null);
	}
}
