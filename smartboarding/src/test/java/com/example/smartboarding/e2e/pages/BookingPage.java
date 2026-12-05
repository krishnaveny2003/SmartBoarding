package com.example.smartboarding.e2e.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

public class BookingPage extends BasePage {
	public BookingPage(WebDriver driver) {
		super(driver);
	}

	public BookingPage open() {
		openRoute("/student/bookings");
		visible(By.tagName("h1"));
		return this;
	}

	public boolean containsBooking(String propertyName, String roomNumber, String bedNumber) {
		return bodyText().contains(propertyName)
				&& bodyText().contains(roomNumber)
				&& bodyText().contains("Bed " + bedNumber);
	}

	public boolean showsHoldingFeeConfirmation() {
		return bodyText().contains("Rs. 200 holding fee")
				|| bodyText().contains("holding fee");
	}
}
