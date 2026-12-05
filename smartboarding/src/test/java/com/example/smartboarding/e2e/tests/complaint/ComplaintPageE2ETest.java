package com.example.smartboarding.e2e.tests.complaint;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.example.smartboarding.e2e.base.BaseTest;
import com.example.smartboarding.e2e.pages.ComplaintPage;
import com.example.smartboarding.e2e.pages.LoginPage;
import com.example.smartboarding.e2e.utils.TestDataFactory;

class ComplaintPageE2ETest extends BaseTest {
	@Test
	void studentCanOpenComplaintTab() {
		new LoginPage(driver).open().signIn(
				TestDataFactory.studentEmail(),
				TestDataFactory.studentPassword(),
				"/student/dashboard");
		var page = new ComplaintPage(driver).open();
		page.showComplaints();
		assertTrue(page.currentUrl().contains("/student/reviews-complaints"));
	}
}
