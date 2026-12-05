package com.example.smartboarding.auth.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record StudentRegistrationRequest(
		@NotBlank @Size(max = 100) String fullName,
		@NotBlank @Email
		@Pattern(
				regexp = "(?i)^[a-z]{7}-[a-z]{2,6}[0-9]{5,8}@stu\\.kln\\.ac\\.lk$",
				message = "Use your University of Kelaniya student email (for example, johnrem-ec22040@stu.kln.ac.lk).")
		@Size(max = 254) String email,
		@NotBlank @Size(min = 6, max = 72) String password,
		@NotBlank @Pattern(regexp = "^[+0-9][0-9 ()-]{6,19}$") String phone,
		@NotBlank String gender,
		@NotBlank @Size(max = 64) String studentId,
		@NotBlank @Size(max = 160) String university,
		@NotBlank @Size(max = 160) String faculty,
		@NotBlank @Size(max = 160) String degree,
		@NotBlank @Size(max = 64) String academicYear,
		@Size(max = 500) String currentAddress,
		@Size(max = 100) String emergencyContactName,
		@Pattern(regexp = "^$|^[+0-9][0-9 ()-]{6,19}$") String emergencyContactPhone,
		@Size(max = 64) String username,
		LocalDate dateOfBirth,
		@Size(max = 64) String semester) {

	public StudentRegistrationRequest(
			String fullName,
			String email,
			String password,
			String phone,
			String gender,
			String studentId,
			String university,
			String faculty,
			String degree,
			String academicYear,
			String currentAddress,
			String emergencyContactName,
			String emergencyContactPhone) {
		this(fullName, email, password, phone, gender, studentId, university, faculty, degree,
				academicYear, currentAddress, emergencyContactName, emergencyContactPhone,
				null, null, null);
	}

	@Override
	public String toString() {
		return "StudentRegistrationRequest[fullName=" + fullName + ", email=" + email
				+ ", password=[REDACTED], phone=[REDACTED], gender=" + gender + "]";
	}
}
