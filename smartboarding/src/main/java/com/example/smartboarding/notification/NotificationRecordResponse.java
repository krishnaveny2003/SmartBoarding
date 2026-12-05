package com.example.smartboarding.notification;

import java.time.Instant;

public record NotificationRecordResponse(
		String id,
		String type,
		String title,
		String message,
		String relatedBookingId,
		String relatedPaymentId,
		boolean isRead,
		String category,
		String link,
		Instant createdAt) {
}
