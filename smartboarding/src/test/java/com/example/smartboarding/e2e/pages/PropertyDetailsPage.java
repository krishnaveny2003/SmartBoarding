package com.example.smartboarding.e2e.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

public class PropertyDetailsPage extends BasePage {
	private static final By SAVE_TO_WISHLIST =
			By.xpath("//button[.//span[normalize-space()='Save to Wishlist']]");
	private static final By SAVED =
			By.xpath("//button[.//span[normalize-space()='Saved']]");

	public PropertyDetailsPage(WebDriver driver) {
		super(driver);
	}

	public PropertyDetailsPage open(String propertyId) {
		openRoute("/student/properties/" + propertyId);
		visible(By.tagName("h1"));
		return this;
	}

	public boolean containsPropertyName(String propertyName) {
		return bodyText().contains(propertyName);
	}

	public boolean containsRoomNumber(String roomNumber) {
		return bodyText().contains(roomNumber);
	}

	public boolean hasLoadedPropertyImage(String propertyName) {
		var image = By.cssSelector("img[alt='" + propertyName + "']");
		visible(image);
		return new WebDriverWait(driver, timeout).until(d -> Boolean.TRUE.equals(
				((JavascriptExecutor) d).executeScript(
						"return arguments[0].complete && arguments[0].naturalWidth > 0;",
						d.findElement(image))));
	}

	public void saveToFavorites() {
		if (driver.findElements(SAVED).isEmpty()) {
			click(SAVE_TO_WISHLIST);
			new WebDriverWait(driver, timeout).until(ExpectedConditions.visibilityOfElementLocated(SAVED));
		}
	}

	public boolean isSavedToFavorites() {
		new WebDriverWait(driver, timeout).until(
				d -> !d.findElements(SAVED).isEmpty() || !d.findElements(SAVE_TO_WISHLIST).isEmpty());
		return !driver.findElements(SAVED).isEmpty();
	}

	public void removeFromFavorites() {
		if (isSavedToFavorites()) {
			click(SAVED);
			new WebDriverWait(driver, timeout)
					.until(ExpectedConditions.visibilityOfElementLocated(SAVE_TO_WISHLIST));
		}
	}

	public void selectAvailableBed(String roomNumber, String bedNumber) {
		var bed = By.xpath("//span[normalize-space()='" + roomNumber
				+ "']/ancestor::div[contains(@class,'space-y-3')][1]"
				+ "//button[.//span[normalize-space()='Bed " + bedNumber
				+ "']]");
		var bedButton = visible(bed);
		((JavascriptExecutor) driver).executeScript(
				"arguments[0].scrollIntoView({block: 'center', inline: 'nearest', behavior: 'instant'});",
				bedButton);
		click(bed);
	}

	public boolean showsSelectedBed(String roomNumber, String bedNumber) {
		return bodyText().contains(roomNumber + " -") && bodyText().contains("Bed " + bedNumber);
	}

	public PropertyDetailsPage openBookingModal() {
		click(By.xpath("//button[normalize-space()='Request Bed Booking']"));
		visible(By.xpath("//*[normalize-space()='Request Student Boarding']"));
		return this;
	}

	public void submitBooking(String specialNotes) {
		var notes = By.cssSelector("textarea");
		if (!driver.findElements(notes).isEmpty()) {
			fill(notes, specialNotes);
		}
		click(By.xpath("//button[normalize-space()='Pay Rs. 200 & Dispatch Request']"));
	}

	public boolean bedIsUnavailable(String roomNumber, String bedNumber) {
		var bed = By.xpath("//span[normalize-space()='" + roomNumber
				+ "']/ancestor::div[contains(@class,'space-y-3')][1]"
				+ "//button[.//span[normalize-space()='Bed " + bedNumber + "']]");
		return visible(bed).isDisplayed() && visible(bed).isEnabled() == false;
	}

	public boolean bedIsAvailable(String roomNumber, String bedNumber) {
		var bed = By.xpath("//span[normalize-space()='" + roomNumber
				+ "']/ancestor::div[contains(@class,'space-y-3')][1]"
				+ "//button[.//span[normalize-space()='Bed " + bedNumber + "']]");
		return visible(bed).isEnabled();
	}

	public boolean showsGenderRestriction() {
		return bodyText().contains("This boarding is not available for your gender.");
	}
}
