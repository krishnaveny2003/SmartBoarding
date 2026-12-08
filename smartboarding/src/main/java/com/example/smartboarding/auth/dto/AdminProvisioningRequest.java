package com.example.smartboarding.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import com.example.smartboarding.common.validation.SriLankanMobileNumber;

public record AdminProvisioningRequest(
		@NotBlank @Size(min = 2, max = 100) String fullName,
		@NotBlank @Email String email,
		@NotBlank @Size(min = 8, max = 72) String password,
		@NotBlank @SriLankanMobileNumber String phone) {

	@Override
	public String toString() {
		return "AdminProvisioningRequest[fullName=" + fullName + ", email=" + email
				+ ", password=[REDACTED], phone=[REDACTED]]";
	}
}
