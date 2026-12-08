package com.example.smartboarding.payment.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record ProcessPaymentRequest(
		@NotBlank @Pattern(regexp = "(?i)^[a-f0-9]{24}$") String bookingId) {
}
