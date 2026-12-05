package com.example.smartboarding.e2e.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.openqa.selenium.interactions.Actions;

public class AdminPropertyPage extends BasePage {
	public AdminPropertyPage(WebDriver driver) {
		super(driver);
	}

	public AdminPropertyPage open() {
		openRoute("/admin/properties");
		visible(By.tagName("h1"));
		return this;
	}

	public boolean isOpen() {
		return currentUrl().contains("/admin/properties");
	}

	public void openDetails(String propertyId) {
		clickScrolled(By.cssSelector("[data-testid='property-details-" + propertyId + "']"));
		visible(By.xpath("//h2[normalize-space()='Submitted property images']"));
	}

	public void approveProperty(String propertyId) {
		clickScrolled(By.xpath(
				"//tr[@data-testid='property-row-" + propertyId + "']//button[normalize-space()='Approve']"));
		click(By.xpath("//button[normalize-space()='Approve property']"));
		waitForRowText(propertyId, "APPROVED");
	}

	public void rejectProperty(String propertyId, String reason) {
		clickScrolled(By.xpath(
				"//tr[@data-testid='property-row-" + propertyId + "']//button[normalize-space()='Reject']"));
		fill(By.id("property-rejection-reason"), reason);
		click(By.xpath("//button[normalize-space()='Reject property']"));
		waitForRowText(propertyId, "REJECTED");
	}

	public boolean rowContains(String propertyId, String text) {
		return visible(By.cssSelector("[data-testid='property-row-" + propertyId + "']"))
				.getText().contains(text);
	}

	public boolean imageVisible(String altText) {
		return !driver.findElements(By.cssSelector("img[alt='" + altText + "']")).isEmpty();
	}

	public void waitForEvidenceImage(String altText) {
		visible(By.cssSelector("img[alt='" + altText + "']"));
	}

	private void waitForRowText(String propertyId, String text) {
		new WebDriverWait(driver, timeout).until(ExpectedConditions.textToBePresentInElementLocated(
				By.cssSelector("[data-testid='property-row-" + propertyId + "']"), text));
	}

	private void clickScrolled(By locator) {
		var element = visible(locator);
		new Actions(driver).moveToElement(element).click().perform();
	}
}
