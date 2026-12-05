package com.example.smartboarding.booking.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateBookingRequest(
		@NotBlank String propertyId,
		@NotBlank String roomId,
		@NotBlank String bedId,
		@NotNull LocalDate moveInDate,
		@NotNull @Min(1) @Max(24) Integer stayDurationMonths,
		@Size(max = 3000) String specialNotes,
		@Size(max = 20) String paymentOption) {
}
