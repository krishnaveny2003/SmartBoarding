package com.example.smartboarding.e2e.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

public class LoginPage extends BasePage {
	private static final By EMAIL = By.cssSelector("input[type='email']");
	private static final By PASSWORD = By.cssSelector("input[type='password']");
	private static final By SUBMIT = By.cssSelector("form button[type='submit']");

	public LoginPage(WebDriver driver) {
		super(driver);
	}

	public LoginPage open() {
		openRoute("/login");
		visible(EMAIL);
		return this;
	}

	public void signIn(String email, String password, String dashboardPath) {
		fill(EMAIL, email);
		fill(PASSWORD, password);
		click(SUBMIT);
		waitForRoute(dashboardPath);
	}

	public void submitCredentials(String email, String password) {
		fill(EMAIL, email);
		fill(PASSWORD, password);
		click(SUBMIT);
	}

	public void submitWithoutCredentials() {
		click(SUBMIT);
	}

	public boolean showsRequiredCredentialsError() {
		return new WebDriverWait(driver, timeout).until(
				ExpectedConditions.textToBePresentInElementLocated(
						By.tagName("body"), "Please provide both your email address and password."));
	}

	public boolean showsLoginError() {
		return new WebDriverWait(driver, timeout).until(
				ExpectedConditions.visibilityOfElementLocated(By.cssSelector(".text-rose-700"))) != null;
	}
}
