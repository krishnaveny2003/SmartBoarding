package com.example.smartboarding.e2e.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

public class OwnerDashboardPage extends BasePage {
	public OwnerDashboardPage(WebDriver driver) {
		super(driver);
	}

	public OwnerDashboardPage open() {
		openRoute("/owner/dashboard");
		visible(By.tagName("h1"));
		return this;
	}

	public boolean isOpen() {
		return currentUrl().contains("/owner/dashboard");
	}

	public OwnerDashboardPage openBookingRequests() {
		openRoute("/owner/booking-requests");
		visible(By.tagName("h1"));
		return this;
	}

	public boolean containsBooking(String propertyName, String roomNumber, String bedNumber) {
		return bodyText().contains(propertyName)
				&& bodyText().contains(roomNumber)
				&& bodyText().contains("Bed " + bedNumber);
	}

	public void acceptFirstDisplayedRequest() {
		click(By.xpath("//button[normalize-space()='Accept Booking Request']"));
		visible(By.xpath("//*[normalize-space()='Accept Student Booking Request']"));
		click(By.xpath("//button[normalize-space()='Confirm Acceptance']"));
		waitForBookingStatus("Confirmed");
	}

	public void rejectFirstDisplayedRequest() {
		click(By.xpath("//button[normalize-space()='Decline Request']"));
		visible(By.xpath("//*[normalize-space()='Decline Booking Request']"));
		click(By.xpath("//button[normalize-space()='Decline Application']"));
		waitForBookingStatus("Rejected");
	}

	private void waitForBookingStatus(String status) {
		new WebDriverWait(driver, timeout).until(ExpectedConditions.visibilityOfElementLocated(
				By.xpath("//span[normalize-space(.)='" + status + "']")));
	}
}
