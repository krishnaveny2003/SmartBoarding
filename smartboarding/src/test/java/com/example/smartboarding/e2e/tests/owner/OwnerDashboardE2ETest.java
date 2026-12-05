package com.example.smartboarding.e2e.tests.owner;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.example.smartboarding.e2e.base.BaseTest;
import com.example.smartboarding.e2e.pages.LoginPage;
import com.example.smartboarding.e2e.pages.OwnerDashboardPage;
import com.example.smartboarding.e2e.utils.TestDataFactory;

class OwnerDashboardE2ETest extends BaseTest {
	@Test
	void ownerCanOpenOwnerDashboard() {
		new LoginPage(driver).open().signIn(
				TestDataFactory.ownerEmail(),
				TestDataFactory.ownerPassword(),
				"/owner/dashboard");

		var dashboard = new OwnerDashboardPage(driver).open();
		assertTrue(dashboard.isOpen());
		assertTrue(dashboard.bodyText().contains(TestDataFactory.propertyName()));
		assertTrue(dashboard.bodyText().toLowerCase().contains("active"));
	}
}
