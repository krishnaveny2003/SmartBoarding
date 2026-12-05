package com.example.smartboarding.e2e.tests.student;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.example.smartboarding.e2e.base.BaseTest;
import com.example.smartboarding.e2e.pages.LoginPage;
import com.example.smartboarding.e2e.pages.StudentDashboardPage;
import com.example.smartboarding.e2e.utils.TestDataFactory;

class StudentDashboardE2ETest extends BaseTest {
	@Test
	void studentDashboardOpensAfterAuthentication() {
		new LoginPage(driver).open().signIn(
				TestDataFactory.studentEmail(),
				TestDataFactory.studentPassword(),
				"/student/dashboard");

		assertTrue(new StudentDashboardPage(driver).open().isOpen());
	}
}
