package com.example.smartboarding.payment.dto;

import jakarta.validation.constraints.NotBlank;

public record ProcessPaymentRequest(
		@NotBlank String bookingId) {
}
