package com.example.smartboarding.e2e.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;

public class RegistrationPaymentPage extends BasePage {
	public RegistrationPaymentPage(WebDriver driver) {
		super(driver);
	}

	public RegistrationPaymentPage open(String email) {
		openRoute("/registration-payment?email=" + email);
		visible(By.tagName("h1"));
		return this;
	}

	public RegistrationPaymentPage openSuccess(String sessionId) {
		openRoute("/registration-payment/success?session_id=" + sessionId);
		visible(By.tagName("h1"));
		return this;
	}

	public void submit(String email, String password) {
		fill(By.cssSelector("input[type='email']"), email);
		fill(By.cssSelector("input[type='password']"), password);
		var button = visible(By.xpath("//button[normalize-space()='Continue to Stripe Checkout']"));
		((JavascriptExecutor) driver).executeScript(
				"arguments[0].scrollIntoView({block:'center',behavior:'instant'});", button);
		click(By.xpath("//button[normalize-space()='Continue to Stripe Checkout']"));
	}

	public boolean showsRegistrationPaymentPage() {
		return bodyText().contains("LKR 250.00");
	}

	public boolean showsSuccess() {
		return bodyText().contains("Registration payment confirmed");
	}

	public boolean showsCancelled() {
		return bodyText().contains("Registration payment not completed");
	}

	public boolean showsMissingSessionError() {
		return bodyText().contains("Stripe checkout session reference is missing");
	}

	public boolean showsPending() {
		return bodyText().contains("Verifying your payment")
				|| bodyText().contains("Payment confirmation is still pending");
	}
}
