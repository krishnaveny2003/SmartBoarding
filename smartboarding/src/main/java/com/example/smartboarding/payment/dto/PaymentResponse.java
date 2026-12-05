package com.example.smartboarding.payment.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record PaymentResponse(
		String id,
		String bookingId,
		String studentName,
		String ownerName,
		String propertyName,
		String roomNumber,
		String transactionRef,
		String receiptNumber,
		String paymentPurpose,
		String paymentMethod,
		BigDecimal amount,
		String currency,
		String status,
		Instant paidAt,
		Instant createdAt,
		String slipUrl,
		String checkoutUrl) {
}
