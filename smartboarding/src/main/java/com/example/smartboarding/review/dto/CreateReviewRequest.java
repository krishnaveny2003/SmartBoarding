package com.example.smartboarding.review.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateReviewRequest(
		@NotBlank @Pattern(regexp = "(?i)^[a-f0-9]{24}$") String bookingId,
		@NotBlank @Pattern(regexp = "(?i)^[a-f0-9]{24}$") String propertyId,
		@NotNull @Min(1) @Max(5) Integer rating,
		@Size(max = 120) String title,
		@NotBlank @Size(max = 2000) String comment) {
}
