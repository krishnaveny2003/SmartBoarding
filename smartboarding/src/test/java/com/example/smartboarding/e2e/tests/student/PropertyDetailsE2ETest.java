package com.example.smartboarding.e2e.tests.student;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.example.smartboarding.e2e.base.BaseTest;
import com.example.smartboarding.e2e.pages.LoginPage;
import com.example.smartboarding.e2e.pages.PropertyDetailsPage;
import com.example.smartboarding.e2e.utils.TestDataFactory;

class PropertyDetailsE2ETest extends BaseTest {
	@Test
	void studentCanInspectConfiguredPropertyAndRoom() {
		new LoginPage(driver).open().signIn(
				TestDataFactory.studentEmail(),
				TestDataFactory.studentPassword(),
				"/student/dashboard");
		var details = new PropertyDetailsPage(driver).open(TestDataFactory.propertyId());

		assertTrue(details.containsPropertyName(TestDataFactory.propertyName()));
		assertTrue(details.containsRoomNumber(TestDataFactory.roomNumber()));
		assertTrue(details.hasLoadedPropertyImage(TestDataFactory.propertyName()));
		assertTrue(details.bodyText().contains("Utility Bill Verified"));
		assertTrue(details.bodyText().contains("Male/Boys"));
		assertTrue(details.bodyText().contains("LKR 25,000"));
		assertTrue(details.bodyText().contains("Campus Distance"));
		assertTrue(details.bodyText().contains("Total beds: 1"));
		assertTrue(details.bodyText().contains("1 available"));
	}
}
