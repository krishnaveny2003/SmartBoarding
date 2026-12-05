package com.example.smartboarding.verification.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record VerificationSubmissionRequest(
		@NotBlank @Size(max = 100) String electricityAccount,
		@NotBlank @Pattern(regexp = "(?i)[a-f0-9]{24}") String documentUrl,
		@Pattern(regexp = "(?i)^$|[a-f0-9]{24}") String nicImageUrl,
		@Pattern(regexp = "(?i)^$|[a-f0-9]{24}") String houseDeedUrl) {
}
