package com.example.smartboarding.e2e.tests.payment;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.example.smartboarding.e2e.base.BaseTest;
import com.example.smartboarding.e2e.pages.LoginPage;
import com.example.smartboarding.e2e.pages.PaymentPage;
import com.example.smartboarding.e2e.utils.TestDataFactory;

class PaymentPageE2ETest extends BaseTest {
	@Test
	void studentCanOpenPaymentHistoryWithoutStartingACharge() {
		new LoginPage(driver).open().signIn(
				TestDataFactory.studentEmail(),
				TestDataFactory.studentPassword(),
				"/student/dashboard");

		assertTrue(new PaymentPage(driver).open().currentUrl().contains("/student/payments"));
	}
}
