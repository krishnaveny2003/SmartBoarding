package com.example.smartboarding.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record OwnerRegistrationRequest(
		@NotBlank @Size(max = 100) String fullName,
		@NotBlank @Email @Size(max = 254) String email,
		@NotBlank @Size(min = 6, max = 72) String password,
		@NotBlank @Pattern(regexp = "^[+0-9][0-9 ()-]{6,19}$") String phone,
		@NotBlank @Size(max = 32) String nic,
		@NotBlank @Size(max = 500) String address,
		@NotBlank @Size(max = 160) String propertyName,
		@Size(max = 40) String propertyType,
		@NotBlank @Pattern(regexp = "(?i)^(Boys|Girls)$") String accommodationGender,
		@NotBlank @Size(max = 500) String propertyAddress,
		@NotNull @DecimalMin("-90.0") @DecimalMax("90.0") Double latitude,
		@NotNull @DecimalMin("-180.0") @DecimalMax("180.0") Double longitude,
		@NotBlank @Size(max = 5000) String propertyDescription,
		@Size(max = 120) String distanceDisplay) {

	@Override
	public String toString() {
		return "OwnerRegistrationRequest[fullName=" + fullName + ", email=" + email
				+ ", password=[REDACTED], phone=[REDACTED], nic=[REDACTED], address=[REDACTED]]";
	}
}
