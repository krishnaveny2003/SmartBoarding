package com.example.smartboarding.e2e.tests.owner;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.example.smartboarding.e2e.base.BaseTest;
import com.example.smartboarding.e2e.pages.BedManagementPage;
import com.example.smartboarding.e2e.pages.LoginPage;
import com.example.smartboarding.e2e.pages.RoomManagementPage;
import com.example.smartboarding.e2e.utils.TestDataFactory;

class RoomManagementE2ETest extends BaseTest {
	@Test
	void ownerCanOpenPropertyAndBedManagementPages() {
		new LoginPage(driver).open().signIn(
				TestDataFactory.ownerEmail(),
				TestDataFactory.ownerPassword(),
				"/owner/dashboard");

		var properties = new RoomManagementPage(driver).open();
		assertTrue(properties.currentUrl().contains("/owner/properties"));
		assertTrue(properties.bodyText().contains(TestDataFactory.propertyName()));
		assertTrue(properties.bodyText().contains("Verified"));

		var rooms = new BedManagementPage(driver).open();
		assertTrue(rooms.currentUrl().contains("/owner/rooms"));
		assertTrue(rooms.bodyText().contains(TestDataFactory.roomNumber()));
	}
}
