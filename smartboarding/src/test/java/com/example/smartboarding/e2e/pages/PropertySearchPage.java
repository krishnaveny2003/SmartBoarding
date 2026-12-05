package com.example.smartboarding.e2e.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

public class PropertySearchPage extends BasePage {
	private static final By KEYWORD = By.cssSelector("input[placeholder*='quiet room']");
	private static final By MAX_PRICE = By.cssSelector("input[placeholder='Max Rs.']");
	private static final By CLEAR_ALL = By.xpath("//button[normalize-space()='Clear all']");
	private static final By PORTAL_HEADER = By.cssSelector("header.sticky");

	public PropertySearchPage(WebDriver driver) {
		super(driver);
	}

	public PropertySearchPage open() {
		openRoute("/student/find");
		visible(KEYWORD);
		return this;
	}

	public PropertySearchPage searchByKeyword(String keyword) {
		fill(KEYWORD, keyword);
		return this;
	}

	public PropertySearchPage setMaximumPrice(String price) {
		fill(MAX_PRICE, price);
		return this;
	}

	public PropertySearchPage selectGenderCategory(String category) {
		click(By.xpath("//label[.//input[@name='genderCat']"
				+ " and .//span[normalize-space()='" + category + "']]"));
		return this;
	}

	public PropertySearchPage clearFilters() {
		var clearAll = visible(CLEAR_ALL);
		var portalHeader = visible(PORTAL_HEADER);
		((JavascriptExecutor) driver).executeScript(
				"const button = arguments[0].getBoundingClientRect();"
						+ "const header = arguments[1].getBoundingClientRect();"
						+ "window.scrollBy(0, button.top - header.bottom - 16);",
				clearAll, portalHeader);
		new WebDriverWait(driver, timeout).until(d -> {
			var button = d.findElement(CLEAR_ALL);
			var header = d.findElement(PORTAL_HEADER);
			return button.isDisplayed() && button.isEnabled()
					&& Boolean.TRUE.equals(((JavascriptExecutor) d).executeScript(
							"const button = arguments[0];"
									+ "const header = arguments[1];"
									+ "const rect = button.getBoundingClientRect();"
									+ "const headerBottom = header.getBoundingClientRect().bottom;"
									+ "const x = rect.left + rect.width / 2;"
									+ "const y = rect.top + rect.height / 2;"
									+ "const hit = document.elementFromPoint(x, y);"
									+ "return rect.top >= headerBottom && y < window.innerHeight"
									+ " && (hit === button || button.contains(hit));",
							button, header));
		});
		click(CLEAR_ALL);
		return this;
	}

	public boolean displays(String expectedText) {
		return bodyText().contains(expectedText);
	}

	public boolean waitForResultsContaining(String expectedText) {
		return new WebDriverWait(driver, timeout)
				.until(ExpectedConditions.textToBePresentInElementLocated(
						By.tagName("body"), expectedText));
	}

	public boolean waitForNoMatchingProperties() {
		return new WebDriverWait(driver, timeout)
				.until(ExpectedConditions.textToBePresentInElementLocated(
						By.tagName("body"), "No properties match your filters"));
	}
}
