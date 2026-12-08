package com.example.smartboarding.comparison.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record AddComparisonRequest(
		@NotBlank @Pattern(regexp = "(?i)^[a-f0-9]{24}$") String propertyId) {
}
