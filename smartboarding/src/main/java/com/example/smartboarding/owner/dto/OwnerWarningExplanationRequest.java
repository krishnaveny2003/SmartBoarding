package com.example.smartboarding.owner.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record OwnerWarningExplanationRequest(
		@NotBlank @Size(min = 10, max = 3000) String explanation) {
}
