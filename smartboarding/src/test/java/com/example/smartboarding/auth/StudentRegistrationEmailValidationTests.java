package com.example.smartboarding.auth;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.Test;

import com.example.smartboarding.auth.dto.StudentRegistrationRequest;

import jakarta.validation.Validation;

class StudentRegistrationEmailValidationTests {
	@Test
	void acceptsUniversityEmailsWithDifferentCourseCodesAndCase() {
		assertTrue(validateEmail("JohnRem-EC22040@Stu.Kln.Ac.Lk").isEmpty());
		assertTrue(validateEmail("abcdeFG-PS202401@stu.kln.ac.lk").isEmpty());
	}

	@Test
	void rejectsWrongDomainNameLengthAndMissingCourseCode() {
		assertFalse(validateEmail("johnrem-ec22040@example.com").isEmpty());
		assertFalse(validateEmail("johnre-ec22040@stu.kln.ac.lk").isEmpty());
		assertFalse(validateEmail("johnrem-22040@stu.kln.ac.lk").isEmpty());
	}

	private static java.util.Set<?> validateEmail(String email) {
		try (var factory = Validation.buildDefaultValidatorFactory()) {
			var request = new StudentRegistrationRequest(
					"Test Student",
					email,
					"password123",
					"+94771234567",
					"Female",
					"STUDENT-1",
					"University of Kelaniya",
					"Science",
					"BSc Computer Science",
					"Year 2",
					null,
					null,
					null);
			return factory.getValidator().validateProperty(request, "email");
		}
	}
}
