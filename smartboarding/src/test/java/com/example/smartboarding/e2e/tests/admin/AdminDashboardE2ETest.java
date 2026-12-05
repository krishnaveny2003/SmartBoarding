package com.example.smartboarding.e2e.tests.admin;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.example.smartboarding.e2e.base.BaseTest;
import com.example.smartboarding.e2e.pages.AdminDashboardPage;
import com.example.smartboarding.e2e.pages.LoginPage;
import com.example.smartboarding.e2e.utils.TestDataFactory;

class AdminDashboardE2ETest extends BaseTest {
	@Test
	void authorizedAdminCanOpenAdminDashboard() {
		new LoginPage(driver).open().signIn(
				TestDataFactory.adminEmail(),
				TestDataFactory.adminPassword(),
				"/admin/dashboard");

		assertTrue(new AdminDashboardPage(driver).open().isOpen());
	}
}
