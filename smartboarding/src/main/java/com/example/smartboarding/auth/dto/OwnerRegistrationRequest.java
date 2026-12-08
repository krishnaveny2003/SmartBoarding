package com.example.smartboarding.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import com.example.smartboarding.common.validation.SriLankanMobileNumber;
import com.example.smartboarding.property.PropertyArea;

public record OwnerRegistrationRequest(
		@NotBlank @Size(max = 100) String fullName,
		@NotBlank @Email @Size(max = 254) String email,
		@NotBlank @Size(min = 8, max = 72) String password,
		@NotBlank @SriLankanMobileNumber String phone,
		@NotBlank @Size(max = 32) String nic,
		@NotBlank @Size(max = 500) String address,
		@NotBlank @Size(max = 160) String propertyName,
		@Size(max = 40) String propertyType,
		@NotBlank @Pattern(regexp = "(?i)^(Boys|Girls)$") String accommodationGender,
		@Size(max = 500) String propertyAddress,
		@NotBlank @Pattern(regexp = PropertyArea.VALIDATION_PATTERN) String area,
		@NotNull @DecimalMin("-90.0") @DecimalMax("90.0") Double latitude,
		@NotNull @DecimalMin("-180.0") @DecimalMax("180.0") Double longitude,
		@NotBlank @Size(max = 5000) String propertyDescription,
		@Size(max = 120) String distanceDisplay,
		@NotBlank @Size(max = 80) String buildingNumber,
		@NotBlank @Size(max = 160) String streetName) {
	public OwnerRegistrationRequest(
			String fullName,
			String email,
			String password,
			String phone,
			String nic,
			String address,
			String propertyName,
			String propertyType,
			String accommodationGender,
			String propertyAddress,
			String area,
			Double latitude,
			Double longitude,
			String propertyDescription,
			String distanceDisplay) {
		this(fullName, email, password, phone, nic, address, propertyName, propertyType,
				accommodationGender, propertyAddress, area, latitude, longitude, propertyDescription,
				distanceDisplay, null, null);
	}

	public OwnerRegistrationRequest(
			String fullName,
			String email,
			String password,
			String phone,
			String nic,
			String address,
			String propertyName,
			String propertyType,
			String accommodationGender,
			String propertyAddress,
			Double latitude,
			Double longitude,
			String propertyDescription,
			String distanceDisplay) {
		this(fullName, email, password, phone, nic, address, propertyName, propertyType,
				accommodationGender, propertyAddress, null, latitude, longitude, propertyDescription,
				distanceDisplay, null, null);
	}

	@Override
	public String toString() {
		return "OwnerRegistrationRequest[fullName=" + fullName + ", email=" + email
				+ ", password=[REDACTED], phone=[REDACTED], nic=[REDACTED], address=[REDACTED]]";
	}
}
