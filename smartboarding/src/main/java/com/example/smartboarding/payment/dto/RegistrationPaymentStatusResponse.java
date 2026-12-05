package com.example.smartboarding.payment.dto;

public record RegistrationPaymentStatusResponse(
		String status,
		String paymentReference,
		String registrationRole,
		String email,
		boolean emailVerified) {
}
