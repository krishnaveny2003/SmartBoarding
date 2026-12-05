package com.example.smartboarding.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record AdminProvisioningRequest(
		@NotBlank @Size(min = 2, max = 100) String fullName,
		@NotBlank @Email String email,
		@NotBlank @Size(min = 8, max = 72) String password,
		@NotBlank @Pattern(regexp = "^\\+?[0-9][0-9()\\-\\s]{6,19}$") String phone) {
}
