package com.example.smartboarding.booking.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateBookingRequest(
		@NotBlank @Pattern(regexp = "(?i)^[a-f0-9]{24}$") String propertyId,
		@NotBlank @Pattern(regexp = "(?i)^[a-f0-9]{24}$") String roomId,
		@NotBlank @Size(max = 80) String bedId,
		@NotNull LocalDate moveInDate,
		@NotNull @Min(1) @Max(24) Integer stayDurationMonths,
		@Size(max = 3000) String specialNotes,
		@Size(max = 20) String paymentOption) {
}
