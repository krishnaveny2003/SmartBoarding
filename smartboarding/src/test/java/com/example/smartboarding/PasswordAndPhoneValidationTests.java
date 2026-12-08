package com.example.smartboarding;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.example.smartboarding.auth.dto.AdminProvisioningRequest;
import com.example.smartboarding.auth.dto.LoginRequest;
import com.example.smartboarding.auth.dto.OwnerRegistrationRequest;
import com.example.smartboarding.auth.dto.ResetPasswordRequest;
import com.example.smartboarding.auth.dto.StudentRegistrationRequest;
import com.example.smartboarding.payment.dto.RegistrationCheckoutRequest;
import com.example.smartboarding.user.dto.ProfileUpdateRequest;

import jakarta.validation.Validation;

class PasswordAndPhoneValidationTests {
	@Test
	void newPasswordsRequireEightCharactersAcrossAllPasswordSettingForms() {
		try (var factory = Validation.buildDefaultValidatorFactory()) {
			var validator = factory.getValidator();
			var newPasswordRequests = List.of(
					new StudentRegistrationRequest(
							"Student", "johnrem-ec22040@stu.kln.ac.lk", "1234567", "0771234567",
							"Female", "student-id", "University", "Faculty", "Degree", "Year 2",
							null, null, null),
					ownerRegistration("1234567"),
					new ResetPasswordRequest("owner@example.com", "123456", "1234567"),
					new AdminProvisioningRequest("Admin User", "admin@example.com", "1234567", "+94771234567"),
					new RegistrationCheckoutRequest("owner@example.com", "1234567"));
			var validPasswordRequests = List.of(
					new StudentRegistrationRequest(
							"Student", "johnrem-ec22040@stu.kln.ac.lk", "12345678", "0771234567",
							"Female", "student-id", "University", "Faculty", "Degree", "Year 2",
							null, null, null),
					ownerRegistration("12345678"),
					new ResetPasswordRequest("owner@example.com", "123456", "12345678"),
					new AdminProvisioningRequest("Admin User", "admin@example.com", "12345678", "+94771234567"),
					new RegistrationCheckoutRequest("owner@example.com", "12345678"));
			var passwordFields = List.of("password", "password", "newPassword", "password", "password");

			for (var index = 0; index < newPasswordRequests.size(); index++) {
				var field = passwordFields.get(index);
				assertTrue(validator.validate(newPasswordRequests.get(index)).stream()
						.anyMatch(violation -> violation.getPropertyPath().toString().equals(field)));
				assertFalse(validator.validate(validPasswordRequests.get(index)).stream()
						.anyMatch(violation -> violation.getPropertyPath().toString().equals(field)));
			}
		}
	}

	@Test
	void loginDoesNotApplyTheNewPasswordMinimum() {
		try (var factory = Validation.buildDefaultValidatorFactory()) {
			assertFalse(factory.getValidator().validate(
					new LoginRequest("person@example.com", "x")).stream()
					.anyMatch(violation -> violation.getPropertyPath().toString().equals("password")));
		}
	}

	@Test
	void acceptsSupportedSriLankanMobileFormatsAndRejectsOtherNumbers() {
		try (var factory = Validation.buildDefaultValidatorFactory()) {
			var validator = factory.getValidator();
			for (var phone : List.of("+94771234567", "0771234567", "+94 77-123 4567")) {
				assertFalse(validator.validate(provisioningRequest(phone)).stream()
						.anyMatch(violation -> violation.getPropertyPath().toString().equals("phone")));
			}
			for (var phone : List.of("+12345678901", "071234567", "07712345678", "07712abc567")) {
				assertTrue(validator.validate(provisioningRequest(phone)).stream()
						.anyMatch(violation -> violation.getPropertyPath().toString().equals("phone")));
			}
		}
	}

	@Test
	void allowsAnEmptyOptionalEmergencyContactPhoneButValidatesProvidedNumbers() {
		try (var factory = Validation.buildDefaultValidatorFactory()) {
			var validator = factory.getValidator();
			var blankEmergencyContact = studentRegistration("0771234567", "");
			var invalidEmergencyContact = studentRegistration("0771234567", "123456789");

			assertFalse(validator.validate(blankEmergencyContact).stream()
					.anyMatch(violation -> violation.getPropertyPath().toString().equals("emergencyContactPhone")));
			assertTrue(validator.validate(invalidEmergencyContact).stream()
					.anyMatch(violation -> violation.getPropertyPath().toString().equals("emergencyContactPhone")));
			assertTrue(validator.validate(new ProfileUpdateRequest(
					null, "+94771234567", null, null, null, " ", null)).stream()
					.anyMatch(violation -> violation.getPropertyPath().toString().equals("emergencyContactPhone")));
			assertFalse(validator.validate(new ProfileUpdateRequest(
					null, "0771234567", null, null, null, "", null)).stream()
					.anyMatch(violation -> Set.of("phone", "emergencyContactPhone")
							.contains(violation.getPropertyPath().toString())));
		}
	}

	@Test
	void passwordBearingRequestStringsRedactSecrets() {
		var secret = "uniquesecret123";
		assertFalse(new AdminProvisioningRequest("Admin User", "admin@example.com", secret, "+94771234567")
				.toString().contains(secret));
		assertFalse(new ResetPasswordRequest("owner@example.com", "123456", secret)
				.toString().contains(secret));
		assertFalse(new RegistrationCheckoutRequest("owner@example.com", secret)
				.toString().contains(secret));
	}

	private static OwnerRegistrationRequest ownerRegistration(String password) {
		return new OwnerRegistrationRequest(
				"Owner", "owner@example.com", password, "0771234567", "123456789V", "Address",
				"Property", "BOARDING_HOUSE", "Boys", "Property Address", "Dalugama",
				6.9744, 79.9161, "Description", null, "1", "Main Road");
	}

	private static AdminProvisioningRequest provisioningRequest(String phone) {
		return new AdminProvisioningRequest("Admin User", "admin@example.com", "password123", phone);
	}

	private static StudentRegistrationRequest studentRegistration(String phone, String emergencyPhone) {
		return new StudentRegistrationRequest(
				"Student", "johnrem-ec22040@stu.kln.ac.lk", "password123", phone,
				"Female", "student-id", "University", "Faculty", "Degree", "Year 2",
				null, null, emergencyPhone);
	}
}
