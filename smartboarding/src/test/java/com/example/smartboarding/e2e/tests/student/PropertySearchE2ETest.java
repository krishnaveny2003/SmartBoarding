package com.example.smartboarding.e2e.tests.student;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import com.example.smartboarding.e2e.base.BaseTest;
import com.example.smartboarding.e2e.config.TestConfig;
import com.example.smartboarding.e2e.pages.LoginPage;
import com.example.smartboarding.e2e.pages.PropertySearchPage;
import com.example.smartboarding.e2e.utils.TestDataFactory;

class PropertySearchE2ETest extends BaseTest {
	@Test
	void studentFindsConfiguredTestPropertyBySearchKeyword() {
		new LoginPage(driver).open().signIn(
				TestDataFactory.studentEmail(),
				TestDataFactory.studentPassword(),
				"/student/dashboard");
		var searchPage = new PropertySearchPage(driver).open()
				.searchByKeyword(TestDataFactory.propertyKeyword());

		new WebDriverWait(driver, TestConfig.explicitWait())
				.until(ExpectedConditions.textToBePresentInElementLocated(
						By.tagName("body"), TestDataFactory.propertyName()));
		assertTrue(searchPage.displays(TestDataFactory.propertyName()));
	}

	@Test
	void studentCanFilterPropertyGenderAndClearFilters() {
		new LoginPage(driver).open().signIn(
				TestDataFactory.studentEmail(),
				TestDataFactory.studentPassword(),
				"/student/dashboard");
		var searchPage = new PropertySearchPage(driver).open()
				.searchByKeyword(TestDataFactory.propertyKeyword());
		assertTrue(searchPage.waitForResultsContaining(TestDataFactory.propertyName()));

		searchPage.selectGenderCategory("Female/Girls");
		assertTrue(searchPage.waitForNoMatchingProperties());
		searchPage.selectGenderCategory("Male/Boys");
		assertTrue(searchPage.waitForResultsContaining(TestDataFactory.propertyName()));
		searchPage.clearFilters();
		assertTrue(searchPage.waitForResultsContaining(TestDataFactory.propertyName()));
	}

	@Test
	void maximumPriceFilterShowsEmptyStateAndCanBeCleared() {
		new LoginPage(driver).open().signIn(
				TestDataFactory.studentEmail(),
				TestDataFactory.studentPassword(),
				"/student/dashboard");
		var searchPage = new PropertySearchPage(driver).open();

		searchPage.setMaximumPrice("24000");
		assertTrue(searchPage.waitForNoMatchingProperties());
		searchPage.clearFilters();
		assertTrue(searchPage.waitForResultsContaining(TestDataFactory.propertyName()));
	}
}
