package com.example.smartboarding;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

import com.example.smartboarding.admin.dto.AdminStatusRequest;
import com.example.smartboarding.booking.dto.CreateBookingRequest;
import com.example.smartboarding.complaint.dto.ComplaintActionRequest;
import com.example.smartboarding.property.dto.PropertyUpdateRequest;

import jakarta.validation.Validation;

class FormRequestValidationTests {
	@Test
	void adminStatusRequestsRejectUnsupportedStatusesAndSuspensionDurations() {
		try (var factory = Validation.buildDefaultValidatorFactory()) {
			var violations = factory.getValidator().validate(new AdminStatusRequest("Paused", null, 0));
			var invalidFields = violations.stream()
					.map(violation -> violation.getPropertyPath().toString())
					.collect(Collectors.toSet());

			assertTrue(invalidFields.containsAll(Set.of("status", "suspensionDays")));
		}
	}

	@Test
	void ownerPropertyUpdatesCannotRequestAdminOnlyListingStates() {
		try (var factory = Validation.buildDefaultValidatorFactory()) {
			var violations = factory.getValidator().validate(new PropertyUpdateRequest(
					null, null, null, null, null, null, null, null, null, null, null,
					null, null, "Suspended", null, null, null));

			assertTrue(violations.stream()
					.anyMatch(violation -> violation.getPropertyPath().toString().equals("status")));
		}
	}

	@Test
	void bookingRequestsRequireDatabaseIdentifiersForPropertyAndRoom() {
		try (var factory = Validation.buildDefaultValidatorFactory()) {
			var request = new CreateBookingRequest(
					"not-an-object-id", "still-not-an-object-id", "1",
					LocalDate.now().plusDays(1), 1, null, null);
			var invalidFields = factory.getValidator().validate(request).stream()
					.map(violation -> violation.getPropertyPath().toString())
					.collect(Collectors.toSet());

			assertTrue(invalidFields.containsAll(Set.of("propertyId", "roomId")));
		}
	}

	@Test
	void complaintActionRequestValidatesItsActionField() {
		try (var factory = Validation.buildDefaultValidatorFactory()) {
			var violations = factory.getValidator().validate(
					new ComplaintActionRequest(null, null, null, null, " "));

			assertTrue(violations.stream()
					.anyMatch(violation -> violation.getPropertyPath().toString().equals("action")));
		}
	}
}
