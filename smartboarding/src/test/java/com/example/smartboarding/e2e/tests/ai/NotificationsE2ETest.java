package com.example.smartboarding.e2e.tests.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.example.smartboarding.e2e.base.BaseTest;
import com.example.smartboarding.e2e.pages.LoginPage;
import com.example.smartboarding.e2e.pages.NotificationsPage;
import com.example.smartboarding.e2e.utils.TestDataFactory;

class NotificationsE2ETest extends BaseTest {
	@Test
	void studentCanViewNotificationsAndFilterUnreadWithoutChangingReadState() {
		new LoginPage(driver).open().signIn(
				TestDataFactory.studentEmail(),
				TestDataFactory.studentPassword(),
				"/student/dashboard");
		var notifications = new NotificationsPage(driver).open();
		var readStatesBeforeFiltering = notifications.notificationReadStates();
		notifications.showUnreadOnly();

		assertTrue(notifications.currentUrl().contains("/student/notifications"));
		assertTrue(notifications.unreadFilterSelected());
		assertEquals(readStatesBeforeFiltering, notifications.notificationReadStates(),
				"Filtering notifications must not change their read states.");
	}
}
