package com.example.smartboarding.payment.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record CreateCheckoutRequest(
		@NotBlank @Pattern(regexp = "(?i)^[a-f0-9]{24}$") String bookingId) {
}
