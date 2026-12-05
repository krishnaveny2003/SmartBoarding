package com.example.smartboarding.e2e.tests.review;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.example.smartboarding.e2e.base.BaseTest;
import com.example.smartboarding.e2e.pages.LoginPage;
import com.example.smartboarding.e2e.pages.ReviewPage;
import com.example.smartboarding.e2e.utils.TestDataFactory;

class ReviewPageE2ETest extends BaseTest {
	@Test
	void studentCanOpenReviewTab() {
		new LoginPage(driver).open().signIn(
				TestDataFactory.studentEmail(),
				TestDataFactory.studentPassword(),
				"/student/dashboard");
		var page = new ReviewPage(driver).open();
		page.showReviews();
		assertTrue(page.currentUrl().contains("/student/reviews-complaints"));
	}
}
