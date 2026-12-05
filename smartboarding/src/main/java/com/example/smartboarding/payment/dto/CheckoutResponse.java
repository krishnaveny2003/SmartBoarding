package com.example.smartboarding.payment.dto;

public record CheckoutResponse(
		String paymentId,
		String checkoutUrl,
		String status,
		String bookingId,
		java.math.BigDecimal amount,
		String currency) {
}
