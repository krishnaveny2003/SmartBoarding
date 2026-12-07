package com.example.smartboarding.auth;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.example.smartboarding.auth.dto.OwnerRegistrationRequest;
import com.example.smartboarding.property.dto.PropertyCreateRequest;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

class OwnerRegistrationAreaValidationTests {
	private static ValidatorFactory validatorFactory;
	private static Validator validator;

	@BeforeAll
	static void setUpValidator() {
		validatorFactory = Validation.buildDefaultValidatorFactory();
		validator = validatorFactory.getValidator();
	}

	@AfterAll
	static void closeValidatorFactory() {
		validatorFactory.close();
	}

	@Test
	void acceptsAnAreaFromTheApprovedList() {
		assertTrue(validator.validate(registrationRequest("Dalugama")).isEmpty());
	}

	@Test
	void rejectsAnAreaOutsideTheApprovedList() {
		assertTrue(validator.validate(registrationRequest("Colombo")).stream()
				.anyMatch(violation -> violation.getPropertyPath().toString().equals("area")));
	}

	@Test
	void rejectsAMissingArea() {
		assertTrue(validator.validate(registrationRequest(null)).stream()
				.anyMatch(violation -> violation.getPropertyPath().toString().equals("area")));
	}

	@Test
	void requiresBuildingNumberAndStreetName() {
		var request = registrationRequest("Dalugama");
		var missingAddressFields = new OwnerRegistrationRequest(
				request.fullName(), request.email(), request.password(), request.phone(), request.nic(),
				request.address(), request.propertyName(), request.propertyType(), request.accommodationGender(),
				request.propertyAddress(), request.area(), request.latitude(), request.longitude(),
				request.propertyDescription(), request.distanceDisplay(), " ", "");

		var violations = validator.validate(missingAddressFields);
		assertTrue(violations.stream()
				.anyMatch(violation -> violation.getPropertyPath().toString().equals("buildingNumber")));
		assertTrue(violations.stream()
				.anyMatch(violation -> violation.getPropertyPath().toString().equals("streetName")));
	}

	@Test
	void propertyCreationRequiresAnApprovedArea() {
		assertTrue(validator.validate(propertyRequest("Kelaniya")).isEmpty());
		assertTrue(validator.validate(propertyRequest(null)).stream()
				.anyMatch(violation -> violation.getPropertyPath().toString().equals("area")));
		assertTrue(validator.validate(propertyRequest("Colombo")).stream()
				.anyMatch(violation -> violation.getPropertyPath().toString().equals("area")));
	}

	private static OwnerRegistrationRequest registrationRequest(String area) {
		return new OwnerRegistrationRequest(
				"Test Owner",
				"owner@example.com",
				"password123",
				"+94771234567",
				"123456789V",
				"Kelaniya",
				"Green View Lodge",
				"BOARDING_HOUSE",
				"Boys",
				"42 Main Road",
				area,
				6.9744,
				79.9161,
				"Student accommodation near campus.",
				"Dalugama",
				"No. 42/3",
				"Kandy Road");
	}

	private static PropertyCreateRequest propertyRequest(String area) {
		return new PropertyCreateRequest(
				null, null, null, null, null, null, null, null, null, null, null, 6.9744, 79.9161,
				null, null, null, area, "No. 42/3", "Kandy Road");
	}
}
