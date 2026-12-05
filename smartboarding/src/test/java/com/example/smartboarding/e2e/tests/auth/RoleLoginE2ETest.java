package com.example.smartboarding.e2e.tests.auth;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.example.smartboarding.e2e.base.BaseTest;
import com.example.smartboarding.e2e.config.TestConfig;
import com.example.smartboarding.e2e.pages.LoginPage;
import com.example.smartboarding.e2e.pages.StudentDashboardPage;
import com.example.smartboarding.e2e.pages.OwnerDashboardPage;
import com.example.smartboarding.e2e.pages.AdminDashboardPage;
import com.example.smartboarding.e2e.utils.TestDataFactory;

class RoleLoginE2ETest extends BaseTest {
	@Test
	void studentCanLogInToStudentPortal() {
		new LoginPage(driver).open().signIn(
				TestDataFactory.studentEmail(),
				TestDataFactory.studentPassword(),
				"/student/dashboard");
		assertTrue(driver.getCurrentUrl().contains("/student/dashboard"));
	}

	@Test
	void ownerCanLogInToOwnerPortal() {
		new LoginPage(driver).open().signIn(
				TestDataFactory.ownerEmail(),
				TestDataFactory.ownerPassword(),
				"/owner/dashboard");
		assertTrue(driver.getCurrentUrl().contains("/owner/dashboard"));
	}

	@Test
	void authorizedAdminCanLogInToAdminPortal() {
		new LoginPage(driver).open().signIn(
				TestDataFactory.adminEmail(),
				TestDataFactory.adminPassword(),
				"/admin/dashboard");
		assertTrue(driver.getCurrentUrl().contains("/admin/dashboard"));
	}

	@Test
	void loginRequiresBothFields() {
		var login = new LoginPage(driver).open();
		login.submitWithoutCredentials();

		assertTrue(login.showsRequiredCredentialsError());
	}

	@Test
	void invalidCredentialsShowAnError() {
		var login = new LoginPage(driver).open();
		login.submitCredentials("missing-e2e-user@invalid.example", "not-a-valid-password");

		assertTrue(login.showsLoginError());
		assertTrue(driver.getCurrentUrl().contains("/login"));
	}

	@Test
	void studentCanLogOutAndProtectedRoutesRequireAuthentication() {
		new LoginPage(driver).open().signIn(
				TestDataFactory.studentEmail(),
				TestDataFactory.studentPassword(),
				"/student/dashboard");
		new StudentDashboardPage(driver).logoutToLogin();
		driver.get(TestConfig.frontendUrl() + "/student/dashboard");

		new LoginPage(driver).waitForRoute("/login");
		assertTrue(driver.getCurrentUrl().contains("/login"));
	}

	@Test
	void ownerCanLogOut() {
		new LoginPage(driver).open().signIn(
				TestDataFactory.ownerEmail(),
				TestDataFactory.ownerPassword(),
				"/owner/dashboard");
		new OwnerDashboardPage(driver).logoutToLogin();

		assertTrue(driver.getCurrentUrl().contains("/login"));
	}

	@Test
	void adminCanLogOut() {
		new LoginPage(driver).open().signIn(
				TestDataFactory.adminEmail(),
				TestDataFactory.adminPassword(),
				"/admin/dashboard");
		new AdminDashboardPage(driver).logoutToLogin();

		assertTrue(driver.getCurrentUrl().contains("/login"));
	}

	@Test
	void studentCannotOpenAdminDashboard() {
		new LoginPage(driver).open().signIn(
				TestDataFactory.studentEmail(),
				TestDataFactory.studentPassword(),
				"/student/dashboard");
		driver.get(TestConfig.frontendUrl() + "/admin/dashboard");

		new LoginPage(driver).waitForRoute("/unauthorized");
		assertTrue(driver.getCurrentUrl().contains("/unauthorized"));
	}

	@Test
	void ownerCannotOpenAdminDashboard() {
		new LoginPage(driver).open().signIn(
				TestDataFactory.ownerEmail(),
				TestDataFactory.ownerPassword(),
				"/owner/dashboard");
		driver.get(TestConfig.frontendUrl() + "/admin/dashboard");

		new LoginPage(driver).waitForRoute("/unauthorized");
		assertTrue(driver.getCurrentUrl().contains("/unauthorized"));
	}
}
