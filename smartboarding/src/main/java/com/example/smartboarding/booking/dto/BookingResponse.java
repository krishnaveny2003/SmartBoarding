package com.example.smartboarding.booking.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record BookingResponse(
		String id,
		String studentId,
		String studentName,
		String studentEmail,
		String studentPhone,
		String studentUniversity,
		String ownerId,
		String ownerName,
		String propertyId,
		String propertyName,
		String roomId,
		String roomNumber,
		String roomType,
		String status,
		String paymentStatus,
		LocalDate moveInDate,
		LocalDate moveOutDate,
		Integer stayDurationMonths,
		BigDecimal monthlyRent,
		BigDecimal depositAmount,
		BigDecimal totalAmount,
		String paymentOption,
		String specialNotes,
		String rejectionReason,
		String cancellationReason,
		String transactionId,
		Instant requestedAt,
		Instant createdAt,
		Instant updatedAt,
		Instant actualCheckInAt,
		Instant actualCheckOutAt,
		Instant stayCompletedAt,
		boolean holdingFeePaid,
		String holdingFeeTransactionId,
		String bedId,
		Integer bedNumber) {
}
