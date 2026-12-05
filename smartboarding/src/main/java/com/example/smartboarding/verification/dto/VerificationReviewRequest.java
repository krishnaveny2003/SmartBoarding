package com.example.smartboarding.verification.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record VerificationReviewRequest(
		@NotBlank @Pattern(regexp = "(?i)Approved|Rejected|Correction Requested") String action,
		@NotBlank @Size(max = 1000) String reviewNotes) {
}
