package com.example.smartboarding.e2e.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

public class PaymentPage extends BasePage {
	public PaymentPage(WebDriver driver) {
		super(driver);
	}

	public PaymentPage open() {
		openRoute("/student/payments");
		visible(By.tagName("h1"));
		return this;
	}
}
