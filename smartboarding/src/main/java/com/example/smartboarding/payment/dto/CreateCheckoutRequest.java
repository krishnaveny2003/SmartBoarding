package com.example.smartboarding.payment.dto;

import jakarta.validation.constraints.NotBlank;

public record CreateCheckoutRequest(
		@NotBlank String bookingId) {
}
