package com.example.smartboarding.e2e.tests.auth;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.example.smartboarding.e2e.base.BaseTest;
import com.example.smartboarding.e2e.pages.StudentRegistrationPage;

class StudentRegistrationPageE2ETest extends BaseTest {
	@Test
	void studentRegistrationRouteLoads() {
		var page = new StudentRegistrationPage(driver).openStudentRegistration();
		assertTrue(page.currentUrl().contains("/register/student"));
	}
}
