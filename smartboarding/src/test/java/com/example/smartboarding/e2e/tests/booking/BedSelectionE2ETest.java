package com.example.smartboarding.e2e.tests.booking;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.example.smartboarding.e2e.base.BaseTest;
import com.example.smartboarding.e2e.pages.LoginPage;
import com.example.smartboarding.e2e.pages.PropertyDetailsPage;
import com.example.smartboarding.e2e.utils.TestDataFactory;

class BedSelectionE2ETest extends BaseTest {
	@Test
	void studentCanSelectAnActuallyAvailableBedWithoutSubmittingBooking() {
		new LoginPage(driver).open().signIn(
				TestDataFactory.studentEmail(),
				TestDataFactory.studentPassword(),
				"/student/dashboard");
		var details = new PropertyDetailsPage(driver).open(TestDataFactory.propertyId());
		details.selectAvailableBed(TestDataFactory.roomNumber(), TestDataFactory.bedNumber());

		assertTrue(details.showsSelectedBed(
				TestDataFactory.roomNumber(), TestDataFactory.bedNumber()));
	}
}
